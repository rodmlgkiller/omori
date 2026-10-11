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
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsAnchorBlockEntity;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
 * own tiles, raised where OMORI draws cliffs (their faces standing, stairs as slopes); every tree, bush, rock,
 * lamp... stands up on its own, turned to the camera, a picture with some depth (its pixels' edges),
 * like WHITE SPACE's things. Built once into GPU buffers. FOREST PLAYGROUND's mirror shows whoever stands in front of
 * it; the spider web hangs in PYREFLY FOREST.
 */
public class HeadspaceAnchorRenderer implements BlockEntityRenderer<HsAnchorBlockEntity> {

    /** Pixels a block (OMORI's 32-pixel tiles are 2 blocks). */
    private static final float PX = 16;
    private static final float THING_DEPTH = 4 / PX;
    private static final int T = 32, SIZE = Headspace.CHUNK;

    private static final ResourceLocation MIRROR = OmoriSprites.rl("textures/headspace/dw_mirror.png");
    /** The floating island's earth (under it and its sides): 32 x 32, one per tile. */
    private static final ResourceLocation EARTH = OmoriSprites.rl("textures/headspace/earth.png");
    /** Raised ground's sides and cliff faces everywhere: the playground's cliff face (map 92's wall tile), one per tile. */
    private static final ResourceLocation CLIFF = OmoriSprites.rl("textures/headspace/cliff.png");
    /** A cave's darkness (all black). */
    private static final ResourceLocation DARKNESS = OmoriSprites.rl("textures/headspace/dark.png");

    /** NORTH COAST's beach (map 90) and the PYREFLY FOREST (152..163), laid next to each other but kept apart. */
    private static boolean beach(int id) {
        return id == 90;
    }

    private static boolean pyrefly(int id) {
        return id >= 152 && id <= 163;
    }

    /** The map the camera is on, once per frame (-1 none). */
    private static int viewerMap = -1;
    private static long viewerFrame = -1;

    /** Whether map id isn't drawn for whoever is on the other side (on the beach, the PYREFLY FOREST; and back). */
    private static boolean hidden(int id) {
        Minecraft mc = Minecraft.getInstance();
        long frame = mc.getFrameTimeNs();
        if (frame != viewerFrame) {
            viewerFrame = frame;
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            viewerMap = Headspace.mapAt(camera.x, camera.y, camera.z);
        }
        return beach(viewerMap) && pyrefly(id) || pyrefly(viewerMap) && beach(id);
    }

    private static final ResourceLocation WEB = OmoriSprites.rl("textures/headspace/objects_web.png");
    private static final int WEB_MAP = Headspace.WEB_MAP, WEB_X = Headspace.WEB_X, WEB_Y = Headspace.WEB_Y;

    /** A part drawn with one texture, in a GPU buffer. */
    private record Part(RenderType type, VertexBuffer buffer) {
    }

    /** A thing standing at (x, y, z) from the anchor (y from the world's 0), drawn with its own picture's buffer. */
    private record Standing(VertexBuffer mesh, float x, float y, float z, boolean fixed) {
    }

    /** A part of a map: its ground, and its things (they turn to the camera). */
    private record Chunk(List<Part> ground, RenderType things, List<Standing> standing) {
    }

    private static final Map<Long, Chunk> CHUNKS = new HashMap<>();
    /** Each thing's picture with its depth, once per map: "map:u,v". */
    private static final Map<String, VertexBuffer> MESHES = new HashMap<>();
    private static final Map<Integer, boolean[]> THING_MASKS = new HashMap<>();
    /** Each things' atlas's texel nearest OMORI's outline purple (#6C0EFF): the outlines' colour. */
    private static final Map<ResourceLocation, int[]> DARK = new HashMap<>();
    /** Things further than this aren't drawn (blocks). */
    private static final double THING_DISTANCE = 112;
    /** How high clouds float over the ground (blocks). */
    private static final float SKY_HEIGHT = 9;

    private static ResourceLocation texture(int id, String kind) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/" + id + kind + ".png");
    }

    @Override
    public void render(HsAnchorBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = entity.getBlockPos();
        DRAWN.add(pos.asLong());
        drawPart(pos, pose, buffers);
    }

    /** The anchors drawn this frame (as block entities). */
    private static final java.util.Set<Long> DRAWN = new java.util.HashSet<>();
    /** How far round the camera the map's parts are drawn anyway (blocks). */
    private static final double PART_DISTANCE = 160;

    /**
     * After the block entities: the parts of the map the camera is on whose anchors weren't drawn (a block entity is
     * only drawn once its section has been built, which the game does as it comes into view: just come to a map, what
     * is behind or far under the camera, BLACK SPACE's anchors 40 blocks under its floor).
     */
    public static void drawMissing(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && Headspace.hasMaps(mc.level)) {
            int id = Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            if (id >= 0 && !hidden(id)) {
                HsMap map = Headspace.map(id);
                HsWorld.Placement at = HsWorld.placement(id);
                for (int cy = 0; cy < map.height; cy += SIZE) {
                    for (int cx = 0; cx < map.width; cx += SIZE) {
                        BlockPos pos = new BlockPos(at.blockX(cx), Headspace.anchorY(id), at.blockZ(cy));
                        double dx = pos.getX() + SIZE - camera.x, dz = pos.getZ() + SIZE - camera.z;
                        if (DRAWN.contains(pos.asLong()) || dx * dx + dz * dz > PART_DISTANCE * PART_DISTANCE
                                || !mc.level.isLoaded(pos)) {
                            continue;
                        }
                        pose.pushPose();
                        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                        drawPart(pos, pose, buffers);
                        pose.popPose();
                    }
                }
                buffers.endBatch();
            }
        }
        DRAWN.clear();
    }

    /** The part of a map whose anchor is at pos (pose at pos). */
    private static void drawPart(BlockPos pos, PoseStack pose, MultiBufferSource buffers) {
        int id = Headspace.anchorMap(pos.getY());
        if (id < 0 || hidden(id)) {
            return;
        }
        HsMap map = Headspace.map(id);
        HsWorld.Placement at = HsWorld.placement(id);
        int cx = (pos.getX() - at.blockX(0)) / 2, cy = (pos.getZ() - at.blockZ(0)) / 2;
        Chunk chunk = CHUNKS.computeIfAbsent(((long) id << 40) | ((long) (cx & 0xFFFFF) << 20) | (cy & 0xFFFFF),
                key -> build(map, at, cx, cy));
        pose.pushPose();
        // The anchor is under the floor: everything is drawn from y 0 of the world (a map in the sky, higher).
        pose.translate(0, -pos.getY() + at.y(), 0);
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        for (Part part : chunk.ground) {
            part.type.setupRenderState();
            part.buffer.bind();
            part.buffer.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            part.type.clearRenderState();
        }
        // The things, each turned to the camera (round its middle, upright).
        if (!chunk.standing.isEmpty()) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            chunk.things.setupRenderState();
            ShaderInstance shader = RenderSystem.getShader();
            VertexBuffer bound = null;
            for (Standing thing : chunk.standing) {
                double dx = camera.x - (pos.getX() + thing.x), dz = camera.z - (pos.getZ() + thing.z);
                if (dx * dx + dz * dz > THING_DISTANCE * THING_DISTANCE) {
                    continue;
                }
                if (bound != thing.mesh) {
                    thing.mesh.bind();
                    bound = thing.mesh;
                }
                Matrix4f matrix = new Matrix4f(modelView).translate(thing.x, thing.y, thing.z);
                if (!thing.fixed) {
                    // (Clouds too: standing up there, turned to the camera.)
                    matrix.rotateY((float) Math.atan2(dx, dz));
                }
                thing.mesh.drawWithShader(matrix, RenderSystem.getProjectionMatrix(), shader);
            }
            VertexBuffer.unbind();
            chunk.things.clearRenderState();
        }
        int x0 = at.blockX(0) - pos.getX(), z0 = at.blockZ(0) - pos.getZ();
        if (id == Headspace.PLAYGROUND && inChunk(cx, cy, Headspace.MIRROR_X, Headspace.MIRROR_Y)) {
            drawMirror(modelView, pos, id, x0 + 2 * Headspace.MIRROR_X + 1, z0 + 2 * Headspace.MIRROR_Y + 1);
        }
        // The picnics' sparkles (DW_IMPORTANTOBJ 7: three drawings, stepping 0 1 2 1), turned to the camera.
        for (int[] p : Headspace.PICNICS) {
            if (p[0] != id || !inChunk(cx, cy, p[3], p[4])) continue;
            int frame = new int[]{0, 1, 2, 1}[(int) (net.minecraft.Util.getMillis() / 180 % 4)];
            float sx = x0 + 2 * p[3] + 1.5F, sz = z0 + 2 * p[4] + 1.5F, sy = 1 + 2 * map.level(p[3], p[4]);
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            pose.pushPose();
            pose.translate(sx, sy, sz);
            pose.mulPose(com.mojang.math.Axis.YP.rotation((float) Math.atan2(camera.x - (pos.getX() + sx), camera.z - (pos.getZ() + sz))));
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(SPARKLE));
            // Its 32 x 32 drawing over the tile, 6 px up (RPG Maker's characters).
            quadXY(consumer, pose, pose.last().pose(), -1, 6 / PX, 1, 2 + 6 / PX, 0, frame / 3F, 0, (frame + 1) / 3F, 1);
            pose.popPose();
        }
        if (id == Headspace.PLAYGROUND && inChunk(cx, cy, Headspace.MAILBOX_X, Headspace.MAILBOX_Y)) {
            drawMailbox(buffers, pose, x0 + 2 * Headspace.MAILBOX_X + 1, 1 + 2 * map.level(Headspace.MAILBOX_X, Headspace.MAILBOX_Y),
                    z0 + 2 * Headspace.MAILBOX_Y + 1);
        }
        // MARI's picture at the picnic, while her cinematic shows it (MariCinematic).
        Vec3 mari = id == Headspace.PLAYGROUND ? MariCinematic.picture() : null;
        if (mari != null && inChunk(cx, cy, 14, 16)) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            MariCinematic.drawPicture(buffers, pose, (float) (mari.x - pos.getX()), (float) (mari.y - at.y()), (float) (mari.z - pos.getZ()),
                    (float) Math.atan2(camera.x - mari.x, camera.z - mari.z));
        }
        // Doors of smoke where a bridge goes off its map to another place (OMORI's "Bridge" ways that teleport):
        // what isn't there isn't seen. One, a little in, its smoke stirring (8 drawings, 120 ms each).
        for (HsMap.Transfer t : map.transfers) {
            if (!"Bridge".equalsIgnoreCase(t.name()) || HsWorld.seam(id, t.map()) || !inChunk(cx, cy, t.x0(), t.y0())) continue;
            boolean west = t.x1() == 0, east = t.x0() == map.width - 1, north = t.y1() == 0;
            boolean acrossZ = west || east;
            float span = 2 * ((acrossZ ? t.y1() - t.y0() : t.x1() - t.x0()) + 1) + 2, high = Math.min(7, span * 1.5F);
            float base = 2 * map.level(t.x0(), t.y0()) + 0.5F;
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(SMOKE_DOOR));
            Matrix4f m = pose.last().pose();
            int frame = (int) (net.minecraft.Util.getMillis() / 120 % 8);
            float v0 = frame / 8F, v1 = (frame + 1) / 8F, in = 0.8F, w = span / 2;
            if (acrossZ) {
                float x = x0 + 2 * t.x0() + (west ? in : 2 - in), zc = z0 + (t.y0() + t.y1() + 1);
                quadZY(consumer, pose, m, zc - w, base, zc + w, base + high, x, 0, v0, 1, v1);
            } else {
                float z = z0 + 2 * t.y0() + (north ? in : 2 - in), xc = x0 + (t.x0() + t.x1() + 1);
                quadXY(consumer, pose, m, xc - w, base, xc + w, base + high, z, 0, v0, 1, v1);
            }
        }
        if (id == WEB_MAP && inChunk(cx, cy, WEB_X, WEB_Y)) {
            // $objects_Web: 96 x 64 drawings (whole, then cut: its third and fourth); <SPRITE OFFSET Y: +8>.
            float x = x0 + 2 * WEB_X + 1 - 3, z = z0 + 2 * WEB_Y + 1 + 0.5F;
            long since = webSince();
            int drawing = since < 0 || since < SLASH_MS ? 0 : since < SLASH_MS + 200 ? 2 : since < SLASH_MS + 400 ? 3 : -1;
            if (drawing >= 0) {
                float u = drawing % 3 * 96 / 288F, v = drawing / 3 * 64 / 256F;
                VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(WEB));
                quadXY(consumer, pose, pose.last().pose(), x, 1, x + 6, 5, z, u, v, u + 96 / 288F, v + 64 / 256F);
            }
            if (since >= 0 && since < SLASH_MS) {
                // OMORI's knife slash across it (4 frames of 80 ms, 174 x 294).
                int frame = (int) (since / 80);
                VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(SLASH));
                float h = 4.5F, w = h * 174 / 294F, mx = x + 3;
                quadXY(consumer, pose, pose.last().pose(), mx - w / 2, 0.75F, mx + w / 2, 0.75F + h, z + 0.05F, 0, frame / 4F, 1, (frame + 1) / 4F);
            }
        }
        pose.popPose();
    }

    /** A door of smoke (64 x 96, an arch) where a bridge goes off its map to another place. */
    private static final ResourceLocation SMOKE_DOOR = OmoriSprites.rl("textures/headspace/smoke_door.png");
    private static final ResourceLocation SPARKLE = OmoriSprites.rl("textures/headspace/sparkle.png");

    /** An upright picture facing east (and west) at x, from (z0, y0) to (z1, y1). */
    private static void quadZY(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float z0, float y0, float z1, float y1, float x,
                               float u0, float v0, float u1, float v1) {
        vertex(consumer, pose, matrix, x, y1, z0, u0, v0);
        vertex(consumer, pose, matrix, x, y0, z0, u0, v1);
        vertex(consumer, pose, matrix, x, y0, z1, u1, v1);
        vertex(consumer, pose, matrix, x, y1, z1, u1, v0);
    }

    private static final ResourceLocation SLASH = OmoriSprites.rl("textures/effect/slash.png");
    private static final long SLASH_MS = 320;
    private static boolean webWhole = true;
    private static long webCut;

    /** How long ago (ms) the web's blocks went (cut), or -1 while it is whole. */
    private static long webSince() {
        Minecraft mc = Minecraft.getInstance();
        boolean whole = mc.level != null && mc.level.getBlockState(Headspace.webBlocks(true).get(0)).is(HeadspaceBlocks.WEB.get());
        long now = net.minecraft.Util.getMillis();
        if (whole) {
            webWhole = true;
            return -1;
        }
        if (webWhole) {
            webWhole = false;
            webCut = now;
        }
        return now - webCut;
    }

    /** The MAILBOX: DW_DungeonNPCs' second character, its slot open and empty (front), shut (back); 64 x 32. */
    private static final ResourceLocation MAILBOX = OmoriSprites.rl("textures/headspace/mailbox.png");
    private static boolean[] mailboxMask;

    /**
     * The MAILBOX in 3D, facing south, its feet at (x, y, z) (the tile's middle): its drawing on the front and back
     * (a pixel a sixteenth of a block, as OMORI's 32 px tile is 2 blocks), 14 px deep, its sides each pixel's edge in
     * the colour just inside it (its blue, not its outline).
     */
    private static void drawMailbox(MultiBufferSource buffers, PoseStack pose, float x, float y, float z) {
        if (mailboxMask == null) {
            mailboxMask = readMask(MAILBOX, 64, 32);
        }
        boolean[] m = mailboxMask;
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(MAILBOX));
        Matrix4f mat = pose.last().pose();
        float px = 1 / 16F, half = 16 * px, front = z + 7 * px, back = z - 7 * px;
        // Front (u 0..0.5) and back (0.5..1, mirrored: seen from behind).
        quad(c, pose, mat, x - half, y + 2, front, x + half, y, front, 0, 0, 0.5F, 1);
        quad(c, pose, mat, x + half, y + 2, back, x - half, y, back, 0.5F, 0, 1, 1);
        for (int py = 0; py < 32; py++) for (int pxi = 0; pxi < 32; pxi++) {
            if (!m[py * 64 + pxi]) continue;
            float x0 = x - half + pxi * px, x1 = x0 + px, y1 = y + 2 - py * px, y0 = y1 - px;
            boolean up = py == 0 || !m[(py - 1) * 64 + pxi], down = py == 31 || !m[(py + 1) * 64 + pxi];
            boolean left = pxi == 0 || !m[py * 64 + pxi - 1], right = pxi == 31 || !m[py * 64 + pxi + 1];
            if (!up && !down && !left && !right) continue;
            // The colour a pixel in from the edge.
            int ix = Math.max(0, Math.min(31, pxi + (left ? 1 : right ? -1 : 0))), iy = Math.max(0, Math.min(31, py + (up ? 1 : down ? -1 : 0)));
            if (!m[iy * 64 + ix]) { ix = pxi; iy = py; }
            float u = (ix + 0.5F) / 64, v = (iy + 0.5F) / 32;
            if (up) { vertex(c, pose, mat, x0, y1, back, u, v); vertex(c, pose, mat, x0, y1, front, u, v); vertex(c, pose, mat, x1, y1, front, u, v); vertex(c, pose, mat, x1, y1, back, u, v); }
            if (down) { vertex(c, pose, mat, x0, y0, front, u, v); vertex(c, pose, mat, x0, y0, back, u, v); vertex(c, pose, mat, x1, y0, back, u, v); vertex(c, pose, mat, x1, y0, front, u, v); }
            if (left) { vertex(c, pose, mat, x0, y1, back, u, v); vertex(c, pose, mat, x0, y0, back, u, v); vertex(c, pose, mat, x0, y0, front, u, v); vertex(c, pose, mat, x0, y1, front, u, v); }
            if (right) { vertex(c, pose, mat, x1, y1, front, u, v); vertex(c, pose, mat, x1, y0, front, u, v); vertex(c, pose, mat, x1, y0, back, u, v); vertex(c, pose, mat, x1, y1, back, u, v); }
        }
    }

    /** An upright quad from its top-left (x0, y0) to its bottom-right (x1, y1), at z. */
    private static void quad(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float y0, float z, float x1, float y1, float z1,
                             float u0, float v0, float u1, float v1) {
        vertex(c, pose, m, x0, y0, z, u0, v0);
        vertex(c, pose, m, x0, y1, z, u0, v1);
        vertex(c, pose, m, x1, y1, z1, u1, v1);
        vertex(c, pose, m, x1, y0, z1, u1, v0);
    }

    private static boolean inChunk(int cx, int cy, int x, int y) {
        return x >= cx && x < cx + SIZE && y >= cy && y < cy + SIZE;
    }

    /**
     * DW_MIRROR (12 x 8 drawings of 32 x 64): empty (its first character), or, to whoever stands in front of it, OMORI
     * alone (the second; nobody else is here) turned the way they are (MIRROR_EFFECT, variable 17); both shimmering
     * through their drawings, a picture with some depth turned to the camera like the forest's things.
     */
    private static void drawMirror(Matrix4f modelView, BlockPos pos, int id, float x, float z) {
        Player player = Minecraft.getInstance().player;
        int character = 0, row = 0;
        // Whoever is near it, on any side (it turns to them): OMORI turned as they are to it, front when they look at it.
        float side = player == null ? 0 : Headspace.mirrorSide(player);
        if (side >= 0) {
            character = 1;
            row = side < 45 || side >= 315 ? 0 : side < 135 ? 2 : side < 225 ? 3 : 1;
        }
        int frame = new int[]{0, 1, 2, 1}[(int) (net.minecraft.Util.getMillis() / 200 % 4)];
        int column = character * 3 + frame, fixedRow = row;
        boolean[] mask = THING_MASKS.computeIfAbsent(-1, k -> readMask(MIRROR, 384, 512));
        VertexBuffer mesh = MESHES.computeIfAbsent("mirror:" + column + "," + row, key -> {
            Quads quads = new Quads();
            addPicture(quads, mask, new Pic(column * 32, fixedRow * 64, 32, 64, 384, 512), -1, 0, 0);
            return quads.upload();
        });
        if (mesh == null) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        RenderType type = RenderType.entityCutoutNoCull(MIRROR);
        type.setupRenderState();
        mesh.bind();
        Matrix4f matrix = new Matrix4f(modelView).translate(x, 1, z)
                .rotateY((float) Math.atan2(camera.x - (pos.getX() + x), camera.z - (pos.getZ() + z)));
        mesh.drawWithShader(matrix, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        VertexBuffer.unbind();
        type.clearRenderState();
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
        float[] data = new float[1024];
        int size;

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
    private static Chunk build(HsMap map, HsWorld.Placement at, int cx, int cy) {
        float tw = map.width * T, th = map.height * T;
        float bx = -2 * cx, bz = -2 * cy;
        Quads ground = new Quads(), earth = new Quads(), cliff = new Quads(), dark = new Quads();
        for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
            for (int tx = cx; tx < Math.min(map.width, cx + SIZE); tx++) {
                if (!HsWorld.owns(map.id, tx, ty)) {
                    continue;
                }
                float x = bx + 2 * tx, z = bz + 2 * ty;
                float u0 = tx * T / tw, u1 = (tx + 1) * T / tw, v0 = ty * T / th, v1 = (ty + 1) * T / th;
                int level = map.level(tx, ty);
                char kind = map.kind(tx, ty);
                float top = 1 + 2 * level;
                // Plain grass (for raised ground's tops OMORI draws with an edge).
                boolean grass = map.grassX >= 0;
                // (Half a pixel in from its sides: nothing of the tiles round it shows at the seams.)
                float gu0 = grass ? (map.grassX * T + 0.5F) / tw : u0, gu1 = grass ? ((map.grassX + 1) * T - 0.5F) / tw : u1;
                float gv0 = grass ? (map.grassY * T + 0.5F) / th : v0, gv1 = grass ? ((map.grassY + 1) * T - 0.5F) / th : v1;
                if (kind == 'r' && level > 0) {
                    // Stairs: four steps of half a block (as walked: HsStepBlock); their picture is this tile and the
                    // one over it (their top), an eighth of it for each step's riser and tread.
                    boolean withTop = map.kind(tx, ty - 1) == 't';
                    float pv0 = withTop ? (ty - 1) * T / th : v0, band = (v1 - pv0) / (withTop ? 8 : 4);
                    float base = top - 2;
                    for (int i = 0; i < 4; i++) {
                        float zf = z + 2 - 0.5F * i, zb = zf - 0.5F, y0 = base + 0.5F * i, y1 = y0 + 0.5F;
                        if (withTop) {
                            float riser1 = v1 - band * 2 * i, riser0 = riser1 - band, tread0 = riser0 - band;
                            ground.upright(x, zf, x + 2, zf, y0, y1, u0, riser0, u1, riser1);
                            ground.flat(x, zb, x + 2, zf, y1, u0, tread0, u1, riser0);
                        } else {
                            float sv1 = v1 - band * i, sv0 = sv1 - band;
                            ground.upright(x, zf, x + 2, zf, y0, y1, u0, sv0, u1, sv1);
                            ground.flat(x, zb, x + 2, zf, y1, u0, sv0, u1, sv1);
                        }
                    }
                } else if (kind == 't' && level > 0) {
                    // Over the stairs (drawn with them): grass.
                    ground.flat(x, z, x + 2, z + 2, top, gu0, gv0, gu1, gv1);
                } else if (kind == 'l') {
                    // A deck's ladder: where it is drawn, plain planks (walked to it); the ladder itself standing up.
                    ground.flat(x, z, x + 2, z + 2, top, gu0, gv0, gu1, gv1);
                    if (map.ladderUp(tx, ty) && map.ladderX >= 0) {
                        addDeckLadder(ground, (map.ladderX + 0.5F) / tw, (map.ladderY + 0.5F) / th, x, z, top, 1 + 2 * map.level(tx, ty - 1));
                    }
                } else if (kind == 'f' && level > 0) {
                    // A cliff's face: standing on the tile's south side; on it, the raised ground behind it, or grass.
                    float bottom = 1 + 2 * Math.min(level - 1, map.level(tx, ty + 1));
                    // Always the map's plain cliff face (things once over this one may have left it incomplete).
                    // (The playground's, where the map has one; else the tile's own picture.)
                    if (map.wallX >= 0) {
                        cliff.upright(x, z + 2, x + 2, z + 2, bottom, top, 0, 0, 1, 1);
                    } else {
                        ground.upright(x, z + 2, x + 2, z + 2, bottom, top, u0, v0, u1, v1);
                    }
                    ground.flat(x, z, x + 2, z + 2, top, gu0, gv0, gu1, gv1);
                } else if (level > 0 && grass && kind != 'k') {
                    // Raised ground's top: grass only (rocks keep their own picture).
                    ground.flat(x, z, x + 2, z + 2, top, gu0, gv0, gu1, gv1);
                } else {
                    ground.flat(x, z, x + 2, z + 2, top, u0, v0, u1, v1);
                }
                // A cave's roof over it: its grass on top, earth under, the cliff where it ends (its mouth).
                if (map.roof(tx, ty) > 0) {
                    float rt = 1 + 2 * map.roof(tx, ty), rb = rt - 2;
                    ground.flat(x, z, x + 2, z + 2, rt, gu0, gv0, gu1, gv1);
                    earth.flat(x, z + 2, x + 2, z, rb, 0, 0, 1, 1);
                    // Its mouth: darkness a little in (walked through), the way in not seen from outside.
                    if (map.roof(tx, ty + 1) == 0) {
                        dark.upright(x, z + 1.7F, x + 2, z + 1.7F, 1, rb, 0, 0, 1, 1);
                    }
                    // Inside, all dark: its floor, under its roof, its walls.
                    dark.flat(x, z, x + 2, z + 2, 1.01F, 0, 0, 1, 1);
                    dark.flat(x, z + 2, x + 2, z, rb - 0.01F, 0, 0, 1, 1);
                    float e = 0.01F;
                    if (map.roof(tx, ty - 1) == 0) dark.upright(x + 2, z + e, x, z + e, 1, rb, 0, 0, 1, 1);
                    if (map.roof(tx - 1, ty) == 0) dark.upright(x + e, z, x + e, z + 2, 1, rb, 0, 0, 1, 1);
                    if (map.roof(tx + 1, ty) == 0) dark.upright(x + 2 - e, z + 2, x + 2 - e, z, 1, rb, 0, 0, 1, 1);
                    int[][] around = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    for (int[] s : around) {
                        int nx = tx + s[0], ny = ty + s[1];
                        if (map.roof(nx, ny) > 0 || 1 + 2 * map.level(nx, ny) >= rt) continue;
                        float yb = Math.max(rb, 1 + 2 * map.level(nx, ny));
                        if (s[1] == -1) cliff.upright(x + 2, z, x, z, yb, rt, 0, 0, 1, 1);
                        if (s[1] == 1) cliff.upright(x, z + 2, x + 2, z + 2, yb, rt, 0, 0, 1, 1);
                        if (s[0] == -1) cliff.upright(x, z, x, z + 2, yb, rt, 0, 0, 1, 1);
                        if (s[0] == 1) cliff.upright(x + 2, z + 2, x + 2, z, yb, rt, 0, 0, 1, 1);
                    }
                }
                // Wherever the ground drops (and no face shows it), a cliff's side down to it: no gaps.
                if (level > 0) {
                    // The playground's cliff face, all round (rocks: their own picture down their sides).
                    boolean rock = kind == 'k';
                    // (Sheer ones: the map's own wall tile, half a pixel in.)
                    boolean own = map.sheer && map.wallX >= 0;
                    Quads side = rock || own ? ground : cliff;
                    float wu0 = rock ? u0 : own ? (map.wallX * T + 0.5F) / tw : 0, wu1 = rock ? u1 : own ? ((map.wallX + 1) * T - 0.5F) / tw : 1;
                    float wv0 = rock ? v0 : own ? (map.wallY * T + 0.5F) / th : 0, wv1 = rock ? v1 : own ? ((map.wallY + 1) * T - 0.5F) / th : 1;
                    int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    for (int[] s : sides) {
                        int nx = tx + s[0], ny = ty + s[1];
                        // Stairs next to it start a tile lower.
                        // Another map's tile (where maps meet) counts as ground level.
                        int below = !HsWorld.owns(map.id, nx, ny) ? 0 : map.kind(nx, ny) == 'r' ? map.level(nx, ny) - 1 : map.level(nx, ny);
                        if (below >= level || s[1] == 1 && kind == 'f' || s[1] == 1 && kind == 'r') continue;
                        if (map.kind(nx, ny) == 'r' && kind == 'r') continue;
                        if (kind == 'r') {
                            // The stairs' own side, step by step, down to the lower ground beside them.
                            if (s[0] == 0) continue;
                            float xs = s[0] == -1 ? x : x + 2, h0 = 1 + 2 * map.level(nx, ny), base = top - 2;
                            for (int i = 0; i < 4; i++) {
                                float y1 = base + 0.5F * (i + 1), zf = z + 2 - 0.5F * i, zb = zf - 0.5F;
                                // (A deck's ladder: each step its own, open under it.)
                                float from = map.hollow ? Math.max(h0, y1 - 0.5F) : h0;
                                if (y1 <= from + 0.01F) continue;
                                float pv0 = wv1 - (wv1 - wv0) * (y1 - from) / 2;
                                side.upright(xs, zb, xs, zf, from, y1, wu0, Math.max(wv0, pv0), wu1, wv1);
                            }
                            continue;
                        }
                        if (s[1] == -1 && kind == 'r') continue;
                        // (A deck: its edge a slab's, a block thick, open under it.)
                        float low = map.hollow ? Math.max(1 + 2 * below, top - 1) : 1 + 2 * below;
                        if (map.sheer && !map.hollow && s[1] == 1) {
                            // Its face, the cliff OMORI draws over the drop (the rows of it up to here), sheer.
                            int rows = Math.min(level - below, ty + 1);
                            ground.upright(x, z + 2, x + 2, z + 2, low, top, u0, (ty + 1 - rows) * T / th, u1, v1);
                            continue;
                        }
                        // A whole tile's picture for each tile of height.
                        for (float yb = low; yb < top - 0.01F; yb += 2) {
                            float yt = Math.min(top, yb + 2);
                            if (s[1] == -1) side.upright(x + 2, z, x, z, yb, yt, wu0, wv0, wu1, wv1);
                            if (s[1] == 1) side.upright(x, z + 2, x + 2, z + 2, yb, yt, wu0, wv0, wu1, wv1);
                            if (s[0] == -1) side.upright(x, z, x, z + 2, yb, yt, wu0, wv0, wu1, wv1);
                            if (s[0] == 1) side.upright(x + 2, z + 2, x + 2, z, yb, yt, wu0, wv0, wu1, wv1);
                        }
                    }
                }
            }
        }
        // Under the map, its earth (a purple striped cliff, OMORI's Terrain): a floor two blocks down, and its sides
        // where the map ends (not where another map goes on), up to the ground. Seen from a map in the sky, or from
        // under one. (Not BLACK SPACE's sequences: nothing under them, black all round.)
        if (!com.omori.omorimod.blackspace.BlackSpace.isSequence(map.id)) {
            float wu0 = 0, wu1 = 1, wv0 = 0, wv1 = 1;
            float under = -1;
            // The map's own sides where it ends: the island's earth, else the playground's cliff.
            Quads edge = java.util.Arrays.stream(HsWorld.SKY).anyMatch(s -> s[1] == map.id) ? earth : cliff;
            for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
                for (int tx = cx; tx < Math.min(map.width, cx + SIZE); tx++) {
                    if (!HsWorld.owns(map.id, tx, ty)) {
                        continue;
                    }
                    float x = bx + 2 * tx, z = bz + 2 * ty;
                    earth.flat(x, z + 2, x + 2, z, under, wu0, wv0, wu1, wv1);
                    int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    for (int[] s : sides) {
                        int nx = tx + s[0], ny = ty + s[1];
                        if (HsWorld.owns(map.id, nx, ny) || HsWorld.anyone(map.id, nx, ny)) {
                            continue;
                        }
                        float top = 1 + 2 * map.level(tx, ty);
                        for (float yb = under; yb < top - 0.01F; yb += 2) {
                            float yt = Math.min(top, yb + 2);
                            if (s[1] == -1) edge.upright(x + 2, z, x, z, yb, yt, wu0, wv0, wu1, wv1);
                            if (s[1] == 1) edge.upright(x, z + 2, x + 2, z + 2, yb, yt, wu0, wv0, wu1, wv1);
                            if (s[0] == -1) edge.upright(x, z, x, z + 2, yb, yt, wu0, wv0, wu1, wv1);
                            if (s[0] == 1) edge.upright(x + 2, z + 2, x + 2, z, yb, yt, wu0, wv0, wu1, wv1);
                        }
                    }
                }
            }
        }
        boolean[] mask = THING_MASKS.computeIfAbsent(map.id, id -> readMask(texture(id, "_things"), map.atlasWidth, map.atlasHeight));
        List<Standing> standing = new ArrayList<>();
        for (int index = 0; index < map.things.size(); index++) {
            HsMap.Thing thing = map.things.get(index);
            // Things cut by the map's sides belong to its nearest tile.
            int tileX = Mth.clamp(Math.floorDiv(thing.left() + thing.w() / 2, T), 0, map.width - 1);
            int tileY = Mth.clamp(Math.floorDiv(thing.planeZ(), T), 0, map.height - 1);
            // (Not a tree buried under another map's raised ground: Headspace.buried.)
            if (inChunk(cx, cy, tileX, tileY)
                    && HsWorld.owns(map.id, tileX, tileY) && !Headspace.buried(map.id, index)) {
                int pmask = thing.picket() ? picketMask(map, thing) : 0;
                VertexBuffer mesh = MESHES.computeIfAbsent(map.id + ":" + thing.u() + "," + thing.v() + (thing.picket() ? ":" + pmask : ""), key -> {
                    Quads quads = new Quads();
                    if (thing.picket()) {
                        addPicket(quads, map, thing, pmask);
                    } else if (thing.ladder()) {
                        addLadder(quads, map, thing);
                    } else if (thing.sign()) {
                        addSign(quads, mask, map, thing);
                    } else if (thing.stand()) {
                        addStand(quads, mask, map, thing);
                    } else if (thing.stage()) {
                        addStage(quads, mask, map, thing);
                    } else if (thing.fence()) {
                        addFence(quads, mask, map, thing);
                    } else if (thing.stop()) {
                        addStop(quads, mask, map, thing);
                    } else if (thing.slide()) {
                        addSlide(quads, mask, map, thing);
                    } else if (thing.swing()) {
                        addSwing(quads, mask, map, thing);
                    } else if (thing.bars()) {
                        addBars(quads, mask, map, thing);
                    } else if (thing.bench()) {
                        addBench(quads, mask, map, thing);
                    } else if (thing.table()) {
                        addTable(quads, mask, map, thing);
                    } else {
                        addThing(quads, mask, map, thing, -thing.w() / PX / 2, 0, 0);
                    }
                    return quads.upload();
                });
                if (mesh != null) {
                    standing.add(new Standing(mesh, bx + (thing.left() + thing.w() / 2F) / PX,
                            1 + 2 * map.level(tileX, tileY) + (thing.sky() ? SKY_HEIGHT : 0), bz + thing.planeZ() / PX, thing.fixed() && !thing.sky()));
                }
            }
        }
        // Fewer binds: the same pictures together.
        standing.sort(java.util.Comparator.comparingInt(s -> System.identityHashCode(s.mesh)));
        List<Part> parts = new ArrayList<>();
        VertexBuffer g = ground.upload();
        if (g != null) parts.add(new Part(RenderType.entityCutoutNoCull(HeadspaceGrounds.of(map)), g));
        VertexBuffer e = earth.upload();
        if (e != null) parts.add(new Part(RenderType.entityCutoutNoCull(EARTH), e));
        VertexBuffer c = cliff.upload();
        if (c != null) parts.add(new Part(RenderType.entityCutoutNoCull(CLIFF), c));
        VertexBuffer d = dark.upload();
        if (d != null) parts.add(new Part(RenderType.entityCutoutNoCull(DARKNESS), d));
        return new Chunk(parts, RenderType.entityCutoutNoCull(texture(map.id, "_things")), standing);
    }

    /**
     * A thing standing on its plane (z), from y0 up, its left side at left: its picture in front and behind, and its
     * pixels' edges between (runs of edges along a row or a column as one quad: each texel keeps its colour).
     */
    /**
     * Whether a walkable lower tile is a ledge's corner: raised ground (one height) north and east of it (1), or north
     * and west (2), and diagonally behind it; else 0.
     */
    private static int corner(HsMap map, int x, int y) {
        if (map.kind(x, y) != '.' || x < 0 || y < 0 || x >= map.width || y >= map.height) {
            return 0;
        }
        int l = map.level(x, y), n = map.level(x, y - 1);
        if (n <= l || map.kind(x, y - 1) == 'r' || map.kind(x, y - 1) == 't') {
            return 0;
        }
        if (map.level(x + 1, y) == n && map.level(x + 1, y - 1) >= n && map.kind(x + 1, y) != 'r') {
            return 1;
        }
        if (map.level(x - 1, y) == n && map.level(x - 1, y - 1) >= n && map.kind(x - 1, y) != 'r') {
            return 2;
        }
        return 0;
    }

    /** A box from (x0, y0, z0) to (x1, y1, z1), all one colour: the texel (px, py) of the thing's picture. */
    private static void box(Quads q, HsMap map, HsMap.Thing t, int px, int py, float x0, float y0, float z0, float x1, float y1, float z1) {
        boxUv(q, (t.u() + px + 0.5F) / map.atlasWidth, (t.v() + py + 0.5F) / map.atlasHeight, x0, y0, z0, x1, y1, z1);
        // A purple outline along each of its edges (OMORI's things are outlined).
        int[] d = DARK.get(texture(map.id, "_things"));
        if (d == null || !outline) {
            return;
        }
        float du = (d[0] + 0.5F) / map.atlasWidth, dv = (d[1] + 0.5F) / map.atlasHeight, e = 0.025F;
        float[] xs = {x0, x1}, ys = {y0, y1}, zs = {z0, z1};
        for (float y : ys) for (float z : zs) boxUv(q, du, dv, x0 - e, y - e, z - e, x1 + e, y + e, z + e);
        for (float x : xs) for (float z : zs) boxUv(q, du, dv, x - e, y0 - e, z - e, x + e, y1 + e, z + e);
        for (float x : xs) for (float y : ys) boxUv(q, du, dv, x - e, y - e, z0 - e, x + e, y + e, z1 + e);
    }

    /**
     * A beam from y0 to y1, x0..x1 wide, leaning in z: its middle at z0 below and z1 above, half hw thick; all one
     * colour (the texel (px, py) of the thing's picture), with the purple outline along its edges.
     */
    private static void slanted(Quads q, HsMap map, HsMap.Thing t, int px, int py, float x0, float x1, float y0, float y1,
                                float z0, float z1, float hw) {
        slantedUv(q, (t.u() + px + 0.5F) / map.atlasWidth, (t.v() + py + 0.5F) / map.atlasHeight, x0, x1, y0, y1, z0, z1, hw);
        int[] d = DARK.get(texture(map.id, "_things"));
        if (d == null) {
            return;
        }
        float du = (d[0] + 0.5F) / map.atlasWidth, dv = (d[1] + 0.5F) / map.atlasHeight, e = 0.025F;
        for (float x : new float[]{x0, x1}) {
            for (float s : new float[]{-hw, hw}) {
                slantedUv(q, du, dv, x - e, x + e, y0, y1, z0 + s, z1 + s, e);
            }
        }
        for (float[] end : new float[][]{{y0, z0}, {y1, z1}}) {
            for (float s : new float[]{-hw, hw}) {
                boxUv(q, du, dv, x0 - e, end[0] - e, end[1] + s - e, x1 + e, end[0] + e, end[1] + s + e);
            }
            for (float x : new float[]{x0, x1}) {
                boxUv(q, du, dv, x - e, end[0] - e, end[1] - hw - e, x + e, end[0] + e, end[1] + hw + e);
            }
        }
    }

    private static void slantedUv(Quads q, float u, float v, float x0, float x1, float y0, float y1, float z0, float z1, float hw) {
        for (float x : new float[]{x0, x1}) {
            q.add(x, y0, z0 - hw, u, v);
            q.add(x, y0, z0 + hw, u, v);
            q.add(x, y1, z1 + hw, u, v);
            q.add(x, y1, z1 - hw, u, v);
        }
        for (float s : new float[]{-hw, hw}) {
            q.add(x0, y0, z0 + s, u, v);
            q.add(x1, y0, z0 + s, u, v);
            q.add(x1, y1, z1 + s, u, v);
            q.add(x0, y1, z1 + s, u, v);
        }
        q.flat(x0, z0 - hw, x1, z0 + hw, y0, u, v, u, v);
        q.flat(x0, z1 - hw, x1, z1 + hw, y1, u, v, u, v);
    }

    /** Whether box() outlines its edges. */
    private static boolean outline = true;

    private static void boxUv(Quads q, float u, float v, float x0, float y0, float z0, float x1, float y1, float z1) {
        q.flat(x0, z0, x1, z1, y1, u, v, u, v);
        q.flat(x0, z0, x1, z1, y0, u, v, u, v);
        q.upright(x0, z1, x1, z1, y0, y1, u, v, u, v);
        q.upright(x1, z0, x0, z0, y0, y1, u, v, u, v);
        q.upright(x0, z0, x0, z1, y0, y1, u, v, u, v);
        q.upright(x1, z1, x1, z0, y0, y1, u, v, u, v);
    }

    /**
     * The hanging bars as real ones: a ladder lying up high (two rails and their rungs) on four posts, in the colours
     * of OMORI's picture of them (its light rail, its rungs, its darker posts).
     */
    private static void addBars(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float len = t.w() / PX, half = len / 2, high = 2.2F, side = 0.55F, rail = 0.12F, post = 0.18F;
        for (float z : new float[]{-side, side}) {
            box(q, map, t, 5, 1, -half + 0.1F + post, high, z - rail / 2, half - 0.1F - post, high + rail, z + rail / 2);
            for (float x : new float[]{-half + 0.1F, half - 0.1F - post}) {
                box(q, map, t, 1, 22, x, 0, z - post / 2, x + post, high + rail + 0.05F, z + post / 2);
            }
        }
        for (float x = -half + 0.5F; x < half - 0.3F; x += 0.5F) {
            box(q, map, t, 9, 4, x, high + 0.02F, -side, x + 0.08F, high + 0.1F, side);
        }
    }

    /**
     * The slide as a slide: its ladder standing at the east end, a small landing on top, and its chute (its pink bed
     * between two rails) going down west to the ground, in the colours of OMORI's picture of it.
     */
    private static void addSlide(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float topY = 2.6F, xTop = 1.6F, xEnd = -2.3F, half = 0.45F;
        int n = 16;
        for (int i = 0; i < n; i++) {
            float f0 = (float) i / n, f1 = (float) (i + 1) / n;
            float x0 = xEnd + (xTop - xEnd) * f0, x1 = xEnd + (xTop - xEnd) * f1;
            float y0 = 0.15F + (topY - 0.15F) * f0 * f0, y1 = 0.15F + (topY - 0.15F) * f1 * f1;
            float lo = Math.min(y0, y1), hi = Math.max(y0, y1);
            box(q, map, t, 38, 40, x0, lo, -half + 0.08F, x1, hi + 0.05F, half - 0.08F);
            box(q, map, t, 34, 40, x0, lo, -half, x1, hi + 0.25F, -half + 0.08F);
            box(q, map, t, 34, 40, x0, lo, half - 0.08F, x1, hi + 0.25F, half);
        }
        box(q, map, t, 45, 23, xTop, topY - 0.1F, -half, xTop + 0.45F, topY + 0.05F, half);
        for (float z : new float[]{-half, half - 0.1F}) {
            box(q, map, t, 59, 50, xTop + 0.35F, 0, z, xTop + 0.45F, topY + 0.6F, z + 0.1F);
        }
        for (float y = 0.4F; y < topY; y += 0.45F) {
            box(q, map, t, 52, 52, xTop + 0.37F, y, -half, xTop + 0.43F, y + 0.06F, half);
        }
    }

    /**
     * The swings as a swing set: a top bar on two A-shaped pairs of legs, and two seats on their ropes, in the colours
     * of OMORI's picture of them (DW_Playground_NPCs: its bar, its legs, its ropes, its yellow seats).
     */
    private static void addSwing(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float half = 2.8F, high = 3.2F, spread = 1.1F, thick = 0.14F;
        box(q, map, t, 40, 45, -half - 0.1F, high, -thick / 2, half + 0.1F, high + thick, thick / 2);
        for (float x : new float[]{-half, half - thick}) {
            for (float dz : new float[]{-spread, spread}) {
                // A leg leaning from the ground out there up to the bar's end: one slanted beam, outlined.
                slanted(q, map, t, 19, 60, x, x + thick, 0, high, dz, 0, thick / 2);
            }
        }
        for (float cx : new float[]{-1.3F, 1.3F}) {
            box(q, map, t, 45, 83, cx - 0.7F, 0.55F, -0.25F, cx + 0.7F, 0.65F, 0.25F);
            for (float rx : new float[]{cx - 0.65F, cx + 0.6F}) {
                box(q, map, t, 35, 60, rx, 0.65F, -0.03F, rx + 0.05F, high, 0.03F);
            }
        }
    }

    /**
     * A crop plot's fence (DW_VastForest's plot, 7 x 6 tiles): pickets and two rails along its top and its sides, and
     * either side of its gate at the bottom, a block high, in the fence's colours.
     */
    private static void addFence(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float w = t.w() / PX, left = -w / 2, top = (14 - t.h() / 2F) / PX, bottom = (172 - t.h() / 2F) / PX;
        float lx = left + 8 / PX, rx = left + w - 8 / PX, high = 1.0F, p = 0.14F;
        // Runs: along z = top (whole width), x = lx and x = rx (top to bottom), z = bottom (the gate's sides).
        // (Corner to corner: nothing sticks out past the side posts.)
        if (t.turned()) {
            // Its gate at the top.
            float full = bottom;
            bottom = top;
            top = full;
        }
        float[][] runs = {{lx, top, rx, top}, {lx, top, lx, bottom}, {rx, top, rx, bottom},
                {lx, bottom, lx + 3.5F, bottom}, {rx - 3.5F, bottom, rx, bottom}};
        for (float[] r : runs) {
            float len = Math.max(Math.abs(r[2] - r[0]), Math.abs(r[3] - r[1]));
            int n = Math.max(1, Math.round(len / 0.5F));
            for (int i = 0; i <= n; i++) {
                float x = r[0] + (r[2] - r[0]) * i / n, z = r[1] + (r[3] - r[1]) * i / n;
                box(q, map, t, 15, 13, x - p / 2, 0, z - p / 2, x + p / 2, high, z + p / 2);
            }
            for (float y : new float[]{0.3F, 0.7F}) {
                box(q, map, t, 15, 13, Math.min(r[0], r[2]), y, Math.min(r[1], r[3]) - 0.04F,
                        Math.max(r[0], r[2]), y + 0.08F, Math.max(r[1], r[3]) + 0.04F);
            }
        }
    }

    /** A bus stop: its back wall (the picture's top two tiles) standing behind its platform (the rest, laid flat). */
    private static void addStop(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float platY = 0.35F, w = t.w() / PX, left = -w / 2;
        int backRows = Math.min(64, t.h() / 2), floorRows = t.h() - backRows;
        float depth = floorRows / PX;
        addPicture(q, mask, new Pic(t.u(), t.v(), t.w(), backRows, map.atlasWidth, map.atlasHeight), left, -depth + 0.1F, platY);
        int from = q.size;
        addPicture(q, mask, new Pic(t.u(), t.v() + backRows, t.w(), floorRows, map.atlasWidth, map.atlasHeight), left, 0, 0);
        for (int i = from; i < q.size; i += 5) {
            float y = q.data[i + 1], z = q.data[i + 2];
            q.data[i + 1] = platY + z;
            q.data[i + 2] = -y;
        }
        // Its sides down to the ground.
        box(q, map, t, t.w() / 2, t.h() - 6, left + 0.1F, 0, -depth + 0.1F, left + w - 0.1F, platY, -0.1F);
    }

    /** The fence pieces' tiles round a piece (1 north, 2 east, 4 south, 8 west). */
    private static int picketMask(HsMap map, HsMap.Thing t) {
        int tx = (t.left() + 1) / T, ty = t.top() / T, mask = 0;
        for (HsMap.Thing o : map.things) {
            if (!o.picket()) continue;
            int ox = (o.left() + 1) / T, oy = o.top() / T;
            if (ox == tx && oy == ty - 1) mask |= 1;
            if (ox == tx + 1 && oy == ty) mask |= 2;
            if (ox == tx && oy == ty + 1) mask |= 4;
            if (ox == tx - 1 && oy == ty) mask |= 8;
        }
        return mask;
    }

    /** A picket fence piece: a picket in its middle, and toward each fence piece round it a rail with its pickets. */
    private static void addPicket(Quads q, HsMap map, HsMap.Thing t, int mask) {
        float p = 0.14F, high = 1.0F;
        box(q, map, t, 0, 0, -p / 2, 0, -p / 2, p / 2, high, p / 2);
        int[][] dirs = {{0, -1, 1}, {1, 0, 2}, {0, 1, 4}, {-1, 0, 8}};
        for (int[] d : dirs) {
            if ((mask & d[2]) == 0) continue;
            float ex = d[0], ez = d[1];
            for (float y : new float[]{0.3F, 0.7F}) {
                box(q, map, t, 0, 0, Math.min(0, ex) - (ex == 0 ? 0.04F : 0), y, Math.min(0, ez) - (ez == 0 ? 0.04F : 0),
                        Math.max(0, ex) + (ex == 0 ? 0.04F : 0), y + 0.08F, Math.max(0, ez) + (ez == 0 ? 0.04F : 0));
            }
            float px = ex * 0.5F, pz = ez * 0.5F;
            box(q, map, t, 0, 0, px - p / 2, 0, pz - p / 2, px + p / 2, high, pz + p / 2);
        }
    }

    /**
     * The ladder up to OTHERWORLD (map 117; general_use's ladder, 15 px wide: rails of 4 px either side, a rung every
     * 7 px): its two rails standing up the whole height, rungs across them, in its pink, outlined.
     */
    /**
     * A deck's ladder (ELEVATOR's, BASIL's tower): straight up against the north side of its tile (x, z its north-west
     * corner), from its floor (y0) to the deck over it (y1); two rails and rungs between, OMORI's white (u, v of the
     * ground picture), as Minecraft's are spaced (where HsLadderBlock climbs it).
     */
    private static void addDeckLadder(Quads q, float u, float v, float x, float z, float y0, float y1) {
        float left = x + 0.4F, right = x + 1.6F, rail = 0.12F, d = 0.14F;
        boxUv(q, u, v, left, y0, z, left + rail, y1 + 0.6F, z + d);
        boxUv(q, u, v, right - rail, y0, z, right, y1 + 0.6F, z + d);
        for (float y = y0 + 0.25F; y < y1 + 0.3F; y += 0.5F) {
            boxUv(q, u, v, left + rail, y, z + 0.02F, right - rail, y + 0.08F, z + d - 0.02F);
        }
    }

    private static void addLadder(Quads q, HsMap map, HsMap.Thing t) {
        float w = t.w() / PX, left = -w / 2, high = t.h() / PX, rail = 4 / PX, d = 0.1F;
        int u = 1, v = t.h() / 2;
        box(q, map, t, u, v, left, 0, -d, left + rail, high, d);
        box(q, map, t, u, v, left + w - rail, 0, -d, left + w, high, d);
        for (float y = 3 / PX; y < high - 2 / PX; y += 7 / PX) {
            box(q, map, t, u, v, left + rail, y, -d / 2, left + w - rail, y + 3 / PX, d / 2);
        }
    }

    /**
     * The signpost out of the playground ([SF]Basil_Sign, 32 x 60): its picture (the post with its arms east and west),
     * and its arm toward the south (BASIL'S HOUSE) as a board sticking out of the post.
     */
    private static void addSign(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float left = -t.w() / PX / 2;
        addPicture(q, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), left, 0, 0);
        float post = left + 15.5F / PX, y0 = (t.h() - 33) / PX, y1 = (t.h() - 26) / PX;
        box(q, map, t, 6, 28, post - 0.05F, y0, THING_DEPTH / 2, post + 0.05F, y1, 0.95F);
    }

    /**
     * The lemonade stand (DW_VastForest's, 60 x 78 as stamped): its counter as a box, the picture's skirt (its last 19
     * rows) in front and its top (the 17 over them) laid flat on it, its sign (the first 37) up at the back on its two
     * posts, and the pitcher standing on the counter.
     */
    private static void addStand(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        int aw = map.atlasWidth, ah = map.atlasHeight, skirt = 19, top = 17, sign = 37;
        float w = t.w() / PX, left = -w / 2, high = skirt / PX, depth = top / PX, signY = high + 0.9F;
        addPicture(q, mask, new Pic(t.u(), t.v() + t.h() - skirt, t.w(), skirt, aw, ah), left, 0, 0);
        int from = q.size;
        addPicture(q, mask, new Pic(t.u(), t.v() + t.h() - skirt - top, t.w(), top, aw, ah), left, 0, 0);
        // Laid flat: the picture's up goes north, its depth up.
        for (int i = from; i < q.size; i += 5) {
            float y = q.data[i + 1], z = q.data[i + 2];
            q.data[i + 1] = high + z;
            q.data[i + 2] = -y;
        }
        // The counter's sides and back.
        box(q, map, t, 30, t.h() - 10, left + 2 / PX, 0, -depth + 0.05F, left + w - 2 / PX, high - 0.02F, -0.05F);
        // The sign at the back, up on its posts (the posts' own colour, under it).
        addPicture(q, mask, new Pic(t.u(), t.v(), t.w(), sign, aw, ah), left, -depth + 0.1F, signY);
        for (float px : new float[]{3, 54}) {
            box(q, map, t, (int) px + 1, sign + 4, left + px / PX, high, -depth + 0.04F, left + (px + 3) / PX, signY + 0.05F, -depth + 0.16F);
        }
        // The pitcher (its picture's columns 9..17, rows 37..46).
        addPicture(q, mask, new Pic(t.u() + 9, t.v() + 37, 9, 10, aw, ah), left + 9 / PX, -0.35F, high);
    }

    /** A stage: its planks (the picture laid flat) raised half a block, with sides down to the ground. */
    private static void addStage(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float platY = 0.5F, w = t.w() / PX, left = -w / 2, depth = (t.h() - 6) / PX;
        int from = q.size;
        addPicture(q, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), left, 0, 0);
        for (int i = from; i < q.size; i += 5) {
            float y = q.data[i + 1], z = q.data[i + 2];
            q.data[i + 1] = platY + z;
            q.data[i + 2] = -y + 6 / PX;
        }
        box(q, map, t, t.w() / 2, t.h() / 2, left + 0.05F, 0, -depth + 0.1F, left + w - 0.05F, platY - 0.02F, -0.1F);
    }

    /**
     * A bench as a bench: its picture's top half (its back's planks) standing at the back, its lower half (the seat,
     * seen from over it in OMORI) lying flat in front at sitting height, and a leg under each corner (the picture's
     * legs' colour).
     */
    private static void addBench(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t) {
        float seatY = 0.55F, w = t.w() / PX, left = -w / 2;
        int backRows = t.h() / 2, seatRows = t.h() - backRows - 3;
        float depth = seatRows / PX;
        Pic back = new Pic(t.u(), t.v(), t.w(), backRows, map.atlasWidth, map.atlasHeight);
        addPicture(quads, mask, back, left, -depth, seatY);
        int from = quads.size;
        addPicture(quads, mask, new Pic(t.u(), t.v() + backRows, t.w(), seatRows, map.atlasWidth, map.atlasHeight), left, 0, 0);
        // Laid flat: the picture's up goes north, its depth up.
        for (int i = from; i < quads.size; i += 5) {
            float y = quads.data[i + 1], z = quads.data[i + 2];
            quads.data[i + 1] = seatY + z;
            quads.data[i + 2] = -y;
        }
        float aw = map.atlasWidth, ah = map.atlasHeight;
        float lu0 = (t.u() + t.w() * 0.12F) / aw, lu1 = lu0 + 1 / aw, lv0 = (t.v() + t.h() - 2) / ah, lv1 = lv0 + 1 / ah;
        float[] xs = {left + w * 0.1F, left + w * 0.86F};
        float[] zs = {-0.08F, -depth + 0.12F};
        for (float lx : xs) {
            for (float lz : zs) {
                float s = 0.1F;
                quads.upright(lx, lz, lx + s, lz, 0, seatY, lu0, lv0, lu1, lv1);
                quads.upright(lx, lz - s, lx + s, lz - s, 0, seatY, lu0, lv0, lu1, lv1);
                quads.upright(lx, lz - s, lx, lz, 0, seatY, lu0, lv0, lu1, lv1);
                quads.upright(lx + s, lz - s, lx + s, lz, 0, seatY, lu0, lv0, lu1, lv1);
            }
        }
    }

    /**
     * A table (BLACK SPACE's): its picture's top rows (its top, what lies on it) laid flat at its height, north of its
     * front; the rest (its front edge and legs) standing under that front.
     */
    private static void addTable(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t) {
        float w = t.w() / PX, left = -w / 2, height = t.tableHeight();
        int topRows = t.tableTopRows();
        addPicture(quads, mask, new Pic(t.u(), t.v() + topRows, t.w(), t.h() - topRows, map.atlasWidth, map.atlasHeight), left, 0, 0);
        int from = quads.size;
        addPicture(quads, mask, new Pic(t.u(), t.v(), t.w(), topRows, map.atlasWidth, map.atlasHeight), left, 0, 0);
        // Laid flat: the picture's up goes north, its depth up.
        for (int i = from; i < quads.size; i += 5) {
            float y = quads.data[i + 1], z = quads.data[i + 2];
            quads.data[i + 1] = height + z;
            quads.data[i + 2] = -y;
        }
    }

    /** A picture u, v, w, h in a texture aw x ah. */
    private record Pic(int u, int v, int w, int h, int aw, int ah) {
    }

    private static void addThing(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t, float left, float z, float y0) {
        addPicture(quads, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), left, z, y0);
    }

    private static void addPicture(Quads quads, boolean[] mask, Pic t, float left, float z, float y0) {
        float aw = t.aw(), ah = t.ah();
        float height = t.h() / PX, front = z + THING_DEPTH / 2, back = z - THING_DEPTH / 2;
        float u0 = t.u() / aw, v0 = t.v() / ah, u1 = (t.u() + t.w()) / aw, v1 = (t.v() + t.h()) / ah;
        quads.upright(left, front, left + t.w() / PX, front, y0, y0 + height, u0, v0, u1, v1);
        quads.upright(left, back, left + t.w() / PX, back, y0, y0 + height, u0, v0, u1, v1);
        for (int y = 0; y < t.h(); y++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                int x = 0;
                while (x < t.w()) {
                    if (!edge(mask, t, x, y, 0, dir)) {
                        x++;
                        continue;
                    }
                    int end = x;
                    while (end + 1 < t.w() && edge(mask, t, end + 1, y, 0, dir)) end++;
                    float py = y0 + (t.h() - y - (dir < 0 ? 0 : 1)) / PX;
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
                    if (!edge(mask, t, x, y, dir, 0)) {
                        y++;
                        continue;
                    }
                    int end = y;
                    while (end + 1 < t.h() && edge(mask, t, x, end + 1, dir, 0)) end++;
                    float px = left + (x + (dir < 0 ? 0 : 1)) / PX;
                    float tu0 = (t.u() + x + 0.25F) / aw, tu1 = (t.u() + x + 0.75F) / aw, tv0 = (t.v() + y) / ah, tv1 = (t.v() + end + 1) / ah;
                    quads.upright(px, back, px, front, y0 + (t.h() - end - 1) / PX, y0 + (t.h() - y) / PX, tu0, tv0, tu1, tv1);
                    y = end + 1;
                }
            }
        }
    }

    /** Whether pixel (x, y) of the thing shows and its neighbour (dx, dy) doesn't. */
    private static boolean edge(boolean[] mask, Pic t, int x, int y, int dx, int dy) {
        if (!opaque(mask, t, x, y)) {
            return false;
        }
        int nx = x + dx, ny = y + dy;
        return nx < 0 || ny < 0 || nx >= t.w() || ny >= t.h() || !opaque(mask, t, nx, ny);
    }

    private static boolean opaque(boolean[] mask, Pic t, int x, int y) {
        int ax = t.u() + x, ay = t.v() + y;
        return ax < t.aw() && ay < t.ah() && mask[ay * t.aw() + ax];
    }

    private static boolean[] readMask(ResourceLocation texture, int w, int h) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        boolean[] mask = new boolean[w * h];
        if (resource.isPresent()) {
            int dark = Integer.MAX_VALUE;
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < Math.min(h, image.getHeight()); y++) {
                    for (int x = 0; x < Math.min(w, image.getWidth()); x++) {
                        mask[y * w + x] = (image.getPixelRGBA(x, y) >>> 24) >= 128;
                        // (NativeImage: ABGR.)
                        int c = image.getPixelRGBA(x, y), dr = (c & 255) - 0x6C, dg = (c >> 8 & 255) - 0x0E, db = (c >> 16 & 255) - 0xFF;
                        int far = dr * dr + dg * dg + db * db;
                        if (mask[y * w + x] && far < dark) {
                            dark = far;
                            DARK.put(texture, new int[]{x, y});
                        }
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
        for (Chunk chunk : CHUNKS.values()) {
            for (Part part : chunk.ground) {
                part.buffer.close();
            }
        }
        CHUNKS.clear();
        MESHES.values().forEach(VertexBuffer::close);
        MESHES.clear();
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
