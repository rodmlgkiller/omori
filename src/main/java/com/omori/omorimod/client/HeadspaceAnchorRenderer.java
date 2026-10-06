package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsAnchorBlockEntity;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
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
 * Draws 16 x 16 tiles of a Vast Forest map from its anchor (see Headspace.ensure: under the floor, at the map's own
 * level): OMORI's art, 16 pixels a block. The ground (the map's picture without its trees) lies at y 1, on the map's
 * own tiles; every tree, bush, rock, lamp... stands up on its own, a picture with some depth (its pixels' edges),
 * like WHITE SPACE's things. Built once into GPU buffers. FOREST PLAYGROUND's mirror shows whoever stands in front of
 * it; the spider web hangs in PYREFLY FOREST.
 */
public class HeadspaceAnchorRenderer implements BlockEntityRenderer<HsAnchorBlockEntity> {

    /** Pixels a block (OMORI's 32-pixel tiles are 2 blocks). */
    private static final float PX = 16;
    private static final float THING_DEPTH = 4 / PX;
    private static final int T = 32, SIZE = Headspace.CHUNK;

    private static final ResourceLocation MIRROR = OmoriSprites.rl("textures/headspace/dw_mirror.png");
    private static final ResourceLocation WEB = OmoriSprites.rl("textures/headspace/objects_web.png");
    private static final int WEB_MAP = 152, WEB_X = 11, WEB_Y = 10;

    /** A part drawn with one texture, in a GPU buffer. */
    private record Part(RenderType type, VertexBuffer buffer) {
    }

    private static final Map<Long, List<Part>> CHUNKS = new HashMap<>();
    private static final Map<Integer, boolean[]> THING_MASKS = new HashMap<>();

    private static ResourceLocation texture(int id, String kind) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/" + id + kind + ".png");
    }

    @Override
    public void render(HsAnchorBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = entity.getBlockPos();
        int id = Headspace.anchorMap(pos.getY());
        if (id < 0) {
            return;
        }
        HsMap map = Headspace.map(id);
        HsWorld.Placement at = HsWorld.placement(id);
        int cx = (pos.getX() - at.blockX(0)) / 2, cy = (pos.getZ() - at.blockZ(0)) / 2;
        List<Part> parts = CHUNKS.computeIfAbsent(((long) id << 40) | ((long) (cx & 0xFFFFF) << 20) | (cy & 0xFFFFF),
                key -> build(map, at, cx, cy));
        pose.pushPose();
        // The anchor is under the floor: everything is drawn from y 0 of the world.
        pose.translate(0, -pos.getY(), 0);
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        for (Part part : parts) {
            part.type.setupRenderState();
            part.buffer.bind();
            part.buffer.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            part.type.clearRenderState();
        }
        int x0 = at.blockX(0) - pos.getX(), z0 = at.blockZ(0) - pos.getZ();
        if (id == Headspace.PLAYGROUND && inChunk(cx, cy, Headspace.MIRROR_X, Headspace.MIRROR_Y)) {
            drawMirror(pose, buffers, id, x0 + 2 * Headspace.MIRROR_X, z0 + 2 * Headspace.MIRROR_Y + 1);
        }
        if (id == WEB_MAP && inChunk(cx, cy, WEB_X, WEB_Y)) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(WEB));
            // $objects_Web: 96 x 64, its first drawing; <SPRITE OFFSET Y: +8>.
            float x = x0 + 2 * WEB_X + 1 - 3, z = z0 + 2 * WEB_Y + 1 + 0.5F;
            quadXY(consumer, pose, pose.last().pose(), x, 1, x + 6, 5, z, 0, 0, 96 / 288F, 64 / 256F);
        }
        pose.popPose();
    }

    private static boolean inChunk(int cx, int cy, int x, int y) {
        return x >= cx && x < cx + SIZE && y >= cy && y < cy + SIZE;
    }

    /**
     * DW_MIRROR (12 x 8 drawings of 32 x 64): empty (its first character), or, to whoever stands in front of it, OMORI
     * (the second) turned the way they are (MIRROR_EFFECT, variable 17).
     */
    private static void drawMirror(PoseStack pose, MultiBufferSource buffers, int id, float x0, float z) {
        Player player = Minecraft.getInstance().player;
        int column = 0, row = 0;
        if (player != null && Headspace.mapAt(player.getX(), player.getZ()) == id
                && Mth.floor(Headspace.tileX(id, player.getX())) == Headspace.MIRROR_X
                && Mth.floor(Headspace.tileY(id, player.getZ())) == Headspace.MIRROR_Y + 1) {
            column = 3 + 1;
            row = switch (Headspace.facing(player.getYRot())) {
                case 4 -> 1;
                case 6 -> 2;
                case 8 -> 3;
                default -> 0;
            };
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(MIRROR));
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
        private float[] data = new float[1024];
        private int size;

        void add(float x, float y, float z, float u, float v) {
            if (size + 5 > data.length) {
                data = java.util.Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = u;
            data[size++] = v;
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

        /** Into a GPU buffer (null if empty). */
        VertexBuffer upload() {
            if (size == 0) {
                return null;
            }
            try (ByteBufferBuilder bytes = new ByteBufferBuilder(size / 5 * DefaultVertexFormat.NEW_ENTITY.getVertexSize() + 64)) {
                BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
                for (int i = 0; i < size; i += 5) {
                    builder.addVertex(data[i], data[i + 1], data[i + 2]).setColor(0xFFFFFFFF).setUv(data[i + 3], data[i + 4])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
                }
                MeshData mesh = builder.build();
                if (mesh == null) {
                    return null;
                }
                VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                buffer.bind();
                buffer.upload(mesh);
                VertexBuffer.unbind();
                return buffer;
            }
        }
    }

    /** Coordinates relative to the anchor's x, z, and the world's y. */
    private static List<Part> build(HsMap map, HsWorld.Placement at, int cx, int cy) {
        float tw = map.width * T, th = map.height * T;
        float bx = -2 * cx, bz = -2 * cy;
        Quads ground = new Quads(), things = new Quads();
        for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
            for (int tx = cx; tx < Math.min(map.width, cx + SIZE); tx++) {
                if (!HsWorld.owns(map.id, tx, ty)) {
                    continue;
                }
                float x = bx + 2 * tx, z = bz + 2 * ty;
                ground.flat(x, z, x + 2, z + 2, 1, tx * T / tw, ty * T / th, (tx + 1) * T / tw, (ty + 1) * T / th);
            }
        }
        boolean[] mask = THING_MASKS.computeIfAbsent(map.id, id -> readMask(texture(id, "_things"), map.atlasWidth, map.atlasHeight));
        for (HsMap.Thing thing : map.things) {
            int tileX = Math.floorDiv(thing.left() + thing.w() / 2, T), tileY = Math.floorDiv(thing.planeZ(), T);
            if (inChunk(cx, cy, tileX, tileY) && tileX >= 0 && tileY >= 0 && tileX < map.width && tileY < map.height
                    && HsWorld.owns(map.id, tileX, tileY)) {
                addThing(things, mask, map, thing, bx, bz);
            }
        }
        List<Part> parts = new ArrayList<>();
        VertexBuffer g = ground.upload(), t = things.upload();
        if (g != null) parts.add(new Part(RenderType.entityCutoutNoCull(texture(map.id, "")), g));
        if (t != null) parts.add(new Part(RenderType.entityCutoutNoCull(texture(map.id, "_things")), t));
        return parts;
    }

    /**
     * A thing standing on its plane: its picture in front and behind, and its pixels' edges between (runs of edges
     * along a row or a column as one quad: each texel keeps its colour).
     */
    private static void addThing(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t, float bx, float bz) {
        float aw = map.atlasWidth, ah = map.atlasHeight;
        float left = bx + t.left() / PX, z = bz + t.planeZ() / PX;
        float height = t.h() / PX, front = z + THING_DEPTH / 2, back = z - THING_DEPTH / 2;
        float u0 = t.u() / aw, v0 = t.v() / ah, u1 = (t.u() + t.w()) / aw, v1 = (t.v() + t.h()) / ah;
        quads.upright(left, front, left + t.w() / PX, front, 1, 1 + height, u0, v0, u1, v1);
        quads.upright(left, back, left + t.w() / PX, back, 1, 1 + height, u0, v0, u1, v1);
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
        return ax < map.atlasWidth && ay < map.atlasHeight && mask[ay * map.atlasWidth + ax];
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
                LogUtils.getLogger().warn("Couldn't read {}", texture, e);
            }
        }
        return mask;
    }

    /** Another world (or resources reloaded): built again; the GPU buffers go. */
    public static void forget() {
        for (List<Part> parts : CHUNKS.values()) {
            for (Part part : parts) {
                part.buffer.close();
            }
        }
        CHUNKS.clear();
        THING_MASKS.clear();
    }

    /** The anchor is under the floor; its part of the map is above (the ladder to OTHERWORLD goes 60 blocks up). */
    @Override
    public AABB getRenderBoundingBox(HsAnchorBlockEntity entity) {
        BlockPos pos = entity.getBlockPos();
        return new AABB(pos.getX() - 6, -30, pos.getZ() - 6, pos.getX() + 2 * SIZE + 6, 80, pos.getZ() + 2 * SIZE + 6);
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
