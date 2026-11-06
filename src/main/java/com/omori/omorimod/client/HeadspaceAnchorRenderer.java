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

    /** The map the camera is on worked out again (the level drawn from another camera this frame: TvFeed). */
    static void forgetViewer() {
        viewerFrame = -1;
    }

    /**
     * Whether map id isn't drawn: not there yet (ForestSegments), or for whoever is on the other side (on the beach, the
     * PYREFLY FOREST; and back).
     */
    private static boolean hidden(int id) {
        Minecraft mc = Minecraft.getInstance();
        long frame = mc.getFrameTimeNs();
        if (frame != viewerFrame) {
            viewerFrame = frame;
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            viewerMap = Headspace.mapAt(camera.x, camera.y, camera.z);
        }
        // (A part of the forest not there yet, ForestSegments: never drawn.)
        return !com.omori.omorimod.headspace.ForestSegments.clientOpen(id) || beach(viewerMap) && pyrefly(id) || pyrefly(viewerMap) && beach(id);
    }

    private static final ResourceLocation WEB = OmoriSprites.rl("textures/headspace/objects_web.png");
    private static final int WEB_MAP = Headspace.WEB_MAP, WEB_X = Headspace.WEB_X, WEB_Y = Headspace.WEB_Y;

    /** A part drawn with one texture, in a GPU buffer. */
    private record Part(RenderType type, VertexBuffer buffer) {
    }

    /**
     * A thing standing at (x, y, z) from the anchor (y from the world's 0), drawn with its own picture's buffer (one a
     * drawing, in turn, if it moves: a pinwheel turning).
     */
    private record Standing(VertexBuffer[] meshes, HsMap.Thing thing, float x, float y, float z, boolean fixed) {
        /** Its drawing now. */
        VertexBuffer mesh() {
            return meshes[thing.frameAt(net.minecraft.Util.getMillis())];
        }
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
        // (Built as it is for the player now: the FOGGY BRIDGE's pier with or without its walkways that come and go.)
        int variant = FoggyPierClient.variant(id, cx, cy);
        Chunk chunk = CHUNKS.computeIfAbsent(((long) id << 44) | ((long) variant << 40) | ((long) (cx & 0xFFFFF) << 20) | (cy & 0xFFFFF),
                key -> build(map, cx, cy, Tiles.of(map.id), variant));
        // Coming back (ForestStoryClient: its segment restored): there and not, a part at a time, jumping about.
        float settled = ForestStoryClient.settled(id);
        float unsettled = 1 - settled;
        long partSeed = pos.asLong() * 0x9E3779B97F4A7C15L;
        if (unsettled > 0 && ForestGlitchTraces.roll(partSeed + net.minecraft.Util.getMillis() / 60) > 0.12F + settled * settled) {
            return;
        }
        // The LOST FOREST, the further in: a part of it gone a moment, or jumping aside (GlitchFoci).
        float[] lost = GlitchFoci.lostPart(id, partSeed);
        if (lost == GlitchFoci.GONE) {
            return;
        }
        pose.pushPose();
        // The anchor is under the floor: everything is drawn from y 0 of the world (a map in the sky, higher).
        pose.translate(0, -pos.getY() + at.y(), 0);
        if (unsettled > 0) {
            long slot = net.minecraft.Util.getMillis() / 90;
            float jump = 1.6F * unsettled * unsettled;
            pose.translate((ForestGlitchTraces.roll(partSeed + slot * 3) - 0.5F) * 2 * jump, (ForestGlitchTraces.roll(partSeed + slot * 5) - 0.5F) * jump,
                    (ForestGlitchTraces.roll(partSeed + slot * 7) - 0.5F) * 2 * jump);
        }
        if (lost != null) {
            pose.translate(lost[0], lost[1], lost[2]);
        }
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
            // (All that stands in the LOST FOREST, the further in the more.)
            float lostGlitch = GlitchFoci.lostWeight(id);
            for (Standing thing : chunk.standing) {
                double dx = camera.x - (pos.getX() + thing.x), dz = camera.z - (pos.getZ() + thing.z);
                if (dx * dx + dz * dz > THING_DISTANCE * THING_DISTANCE) {
                    continue;
                }
                VertexBuffer mesh = thing.mesh();
                if (bound != mesh) {
                    mesh.bind();
                    bound = mesh;
                }
                Matrix4f matrix = new Matrix4f(modelView).translate(thing.x, thing.y, thing.z);
                if (!thing.fixed) {
                    // (Clouds too: standing up there, turned to the camera.)
                    matrix.rotateY((float) Math.atan2(dx, dz));
                }
                // Near where the forest isn't yet (once "Mari?" has appeared): jumping aside, stretched, flickering
                // out, a red or cyan ghost beside it.
                float glitch = Math.max(Math.max(unsettled, lostGlitch), ForestGlitchTraces.near(pos.getX() + thing.x, pos.getZ() + thing.z));
                if (glitch > 0) {
                    long seed = (long) (thing.x * 73856093) ^ (long) (thing.z * 19349663) ^ (long) (pos.asLong() * 31);
                    long slot = net.minecraft.Util.getMillis() / 70 + (seed & 15);
                    if (ForestGlitchTraces.roll(seed + slot) < glitch * 0.16F) {
                        continue;
                    }
                    if (ForestGlitchTraces.roll(seed + slot * 3 + 1) < glitch * 0.55F) {
                        matrix.translate((ForestGlitchTraces.roll(seed + slot * 5 + 2) - 0.5F) * 1.1F * glitch, 0, 0)
                                .scale(1 + (ForestGlitchTraces.roll(seed + slot * 7 + 3) - 0.5F) * 0.5F * glitch, 1, 1);
                    }
                    if (ForestGlitchTraces.roll(seed + slot * 11 + 4) < glitch * 0.35F) {
                        boolean red = ForestGlitchTraces.roll(seed + slot * 13 + 5) < 0.5F;
                        RenderSystem.setShaderColor(red ? 1 : 0.3F, red ? 0.3F : 1, red ? 0.4F : 1, 1);
                        mesh.drawWithShader(new Matrix4f(matrix).translate((red ? -0.22F : 0.22F) * (0.5F + glitch), 0, -0.05F),
                                RenderSystem.getProjectionMatrix(), shader);
                        RenderSystem.setShaderColor(1, 1, 1, 1);
                    }
                }
                mesh.drawWithShader(matrix, RenderSystem.getProjectionMatrix(), shader);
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
        // (Until "Mari?" takes it: while its block is there.)
        if (id == Headspace.PLAYGROUND && inChunk(cx, cy, Headspace.MAILBOX_X, Headspace.MAILBOX_Y) && mailboxThere(at)) {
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
        // what isn't there isn't seen. One, a little in, its smoke stirring (8 drawings, 120 ms each), and as deep as
        // SMOKE_DEPTH out past it (more of it, a layer every SMOKE_LAYER, each a little further on in its stirring):
        // nothing empty seen behind it, from any side.
        for (HsMap.Transfer t : map.transfers) {
            // (Not one gone for the player: the FOGGY BRIDGE's pier's way back, FoggyPier.)
            if (!"Bridge".equalsIgnoreCase(t.name()) || HsWorld.seam(id, t.map()) || FoggyPierClient.hidesWay(id, t)) continue;
            boolean west = t.x1() == 0, east = t.x0() == map.width - 1, north = t.y1() == 0;
            boolean acrossZ = west || east;
            // Over the bridge itself (what of the way can be walked on), as wide as it: not the water by it.
            int from = acrossZ ? t.y0() : t.x0(), to = acrossZ ? t.y1() : t.x1(), walkedFrom = to + 1, walkedTo = from - 1;
            for (int a = from; a <= to; a++) {
                char c = acrossZ ? map.cell(t.x0(), a) : map.cell(a, t.y0());
                if (c == '.' || c == ',') {
                    walkedFrom = Math.min(walkedFrom, a);
                    walkedTo = Math.max(walkedTo, a);
                }
            }
            if (walkedFrom > walkedTo) {
                walkedFrom = from;
                walkedTo = to;
            }
            int tx = acrossZ ? t.x0() : walkedFrom, ty = acrossZ ? walkedFrom : t.y0();
            if (!inChunk(cx, cy, tx, ty)) continue;
            float span = 2 * (walkedTo - walkedFrom + 1) + 2, high = Math.min(7, span * 1.5F);
            float base = 2 * map.level(tx, ty) + 0.5F;
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(SMOKE_DOOR));
            Matrix4f m = pose.last().pose();
            int frame = (int) (net.minecraft.Util.getMillis() / 120 % 8);
            float in = 0.8F, w = span / 2;
            for (int k = 0; k * SMOKE_LAYER <= SMOKE_DEPTH; k++) {
                float out = k * SMOKE_LAYER;
                int f = (frame + k) % 8;
                float v0 = f / 8F, v1 = (f + 1) / 8F;
                if (acrossZ) {
                    // (Its planks' side drawn under them too: the middle of what is seen, that much further south.)
                    float x = x0 + 2 * t.x0() + (west ? in - out : 2 - in + out), zc = z0 + (walkedFrom + walkedTo + 1) + BRIDGE_SIDE_PX / 32F;
                    quadZY(consumer, pose, m, zc - w, base, zc + w, base + high, x, 0, v0, 1, v1);
                } else {
                    float z = z0 + 2 * t.y0() + (north ? in - out : 2 - in + out), xc = x0 + (walkedFrom + walkedTo + 1);
                    quadXY(consumer, pose, m, xc - w, base, xc + w, base + high, z, 0, v0, 1, v1);
                }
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

    // ---------------------------------------------------------------- pieces drawn elsewhere (GLITCH RIFTS)

    /** A piece of a map built to be drawn somewhere else: its parts (16 x 16 tiles each) and where each starts. */
    public static final class Piece {
        private final List<Chunk> chunks = new ArrayList<>();
        private final List<int[]> starts = new ArrayList<>();
        private final int x0, y0;

        private Piece(int x0, int y0) {
            this.x0 = x0;
            this.y0 = y0;
        }
    }

    /** Builds what {@code tiles} has of map id's tiles (x0, y0) to (x1, y1) (inclusive), to draw elsewhere. */
    public static Piece piece(int id, int x0, int y0, int x1, int y1, Tiles tiles) {
        HsMap map = Headspace.map(id);
        Piece piece = new Piece(x0, y0);
        for (int cy = y0; cy <= y1; cy += SIZE) {
            for (int cx = x0; cx <= x1; cx += SIZE) {
                int fx = cx, fy = cy, tx1 = Math.min(x1, cx + SIZE - 1), ty1 = Math.min(y1, cy + SIZE - 1);
                Tiles inside = new Tiles() {
                    public boolean own(int tx, int ty) {
                        return tx >= fx && ty >= fy && tx <= tx1 && ty <= ty1 && tiles.own(tx, ty);
                    }

                    public boolean other(int tx, int ty) {
                        return tiles.own(tx, ty);
                    }

                    public boolean buried(int index) {
                        return tiles.buried(index);
                    }
                };
                piece.chunks.add(build(map, cx, cy, inside, 0));
                piece.starts.add(new int[]{cx, cy});
            }
        }
        return piece;
    }

    /** Lets go of a piece's buffers (its things' pictures are the map's, kept). */
    public static void free(Piece piece) {
        for (Chunk chunk : piece.chunks) {
            for (Part part : chunk.ground) {
                part.buffer.close();
            }
        }
        piece.chunks.clear();
    }

    /**
     * Draws a piece with its tile (x0, y0)'s corner at x, z of the world and the map's ground (its y 1) at y + 1 (the pose
     * the camera's, before moving to it): glitched by {@code glitch} (0 to 1): its parts jumping about and missing for
     * a moment, its things jumping aside, stretched, flickering, a red or cyan ghost beside them.
     */
    public static void drawPiece(Piece piece, PoseStack pose, Vec3 camera, double x, double y, double z, float glitch, long seed) {
        long now = net.minecraft.Util.getMillis();
        for (int i = 0; i < piece.chunks.size(); i++) {
            Chunk chunk = piece.chunks.get(i);
            int[] start = piece.starts.get(i);
            double px = x + 2 * (start[0] - piece.x0), pz = z + 2 * (start[1] - piece.y0);
            long partSeed = seed * 31 + i * 0x9E3779B97F4A7C15L;
            if (glitch > 0 && ForestGlitchTraces.roll(partSeed + now / 70) < glitch * 0.08F) {
                continue;
            }
            pose.pushPose();
            pose.translate(px - camera.x, y - camera.y, pz - camera.z);
            if (glitch > 0) {
                long slot = now / 90;
                float jump = 0.35F * glitch;
                if (ForestGlitchTraces.roll(partSeed + slot) < 0.3F * glitch) {
                    pose.translate((ForestGlitchTraces.roll(partSeed + slot * 3) - 0.5F) * 2 * jump, (ForestGlitchTraces.roll(partSeed + slot * 5) - 0.5F) * jump,
                            (ForestGlitchTraces.roll(partSeed + slot * 7) - 0.5F) * 2 * jump);
                }
            }
            Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
            for (Part part : chunk.ground) {
                part.type.setupRenderState();
                part.buffer.bind();
                part.buffer.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
                VertexBuffer.unbind();
                part.type.clearRenderState();
            }
            if (!chunk.standing.isEmpty()) {
                chunk.things.setupRenderState();
                ShaderInstance shader = RenderSystem.getShader();
                VertexBuffer bound = null;
                for (Standing thing : chunk.standing) {
                    double dx = camera.x - (px + thing.x), dz = camera.z - (pz + thing.z);
                    if (dx * dx + dz * dz > THING_DISTANCE * THING_DISTANCE) {
                        continue;
                    }
                    VertexBuffer mesh = thing.mesh();
                    if (bound != mesh) {
                        mesh.bind();
                        bound = mesh;
                    }
                    Matrix4f matrix = new Matrix4f(modelView).translate(thing.x, thing.y, thing.z);
                    if (!thing.fixed) {
                        matrix.rotateY((float) Math.atan2(dx, dz));
                    }
                    if (glitch > 0) {
                        long thingSeed = (long) (thing.x * 73856093) ^ (long) (thing.z * 19349663) ^ partSeed;
                        long slot = now / 70 + (thingSeed & 15);
                        if (ForestGlitchTraces.roll(thingSeed + slot) < glitch * 0.16F) {
                            continue;
                        }
                        if (ForestGlitchTraces.roll(thingSeed + slot * 3 + 1) < glitch * 0.55F) {
                            matrix.translate((ForestGlitchTraces.roll(thingSeed + slot * 5 + 2) - 0.5F) * 1.1F * glitch, 0, 0)
                                    .scale(1 + (ForestGlitchTraces.roll(thingSeed + slot * 7 + 3) - 0.5F) * 0.5F * glitch, 1, 1);
                        }
                        if (ForestGlitchTraces.roll(thingSeed + slot * 11 + 4) < glitch * 0.35F) {
                            boolean red = ForestGlitchTraces.roll(thingSeed + slot * 13 + 5) < 0.5F;
                            RenderSystem.setShaderColor(red ? 1 : 0.3F, red ? 0.3F : 1, red ? 0.4F : 1, 1);
                            mesh.drawWithShader(new Matrix4f(matrix).translate((red ? -0.22F : 0.22F) * (0.5F + glitch), 0, -0.05F),
                                    RenderSystem.getProjectionMatrix(), shader);
                            RenderSystem.setShaderColor(1, 1, 1, 1);
                        }
                    }
                    mesh.drawWithShader(matrix, RenderSystem.getProjectionMatrix(), shader);
                }
                VertexBuffer.unbind();
                chunk.things.clearRenderState();
            }
            pose.popPose();
        }
    }

    /**
     * How far (map pixels) a bridge running east-west draws its planks' side into the row south of the one walked on
     * (maps 101 to 104: the planks over pixels 352 to 391 of row 11's 352 to 383); one running north-south is drawn
     * on its column's middle.
     */
    private static final int BRIDGE_SIDE_PX = 8;
    /** A door of smoke (64 x 96, an arch) where a bridge goes off its map to another place. */
    private static final ResourceLocation SMOKE_DOOR = OmoriSprites.rl("textures/headspace/smoke_door.png");
    /** How far a door of smoke goes on out past its face (blocks), a layer of it every... */
    private static final float SMOKE_DEPTH = 3, SMOKE_LAYER = 0.25F;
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
    /** Whether the playground's MAILBOX is still there (its block: MariShop takes it). */
    private static boolean mailboxThere(HsWorld.Placement at) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null || mc.level.getBlockState(new BlockPos(at.blockX(Headspace.MAILBOX_X), at.y() + 1 + 2 * Headspace.map(Headspace.PLAYGROUND)
                .level(Headspace.MAILBOX_X, Headspace.MAILBOX_Y), at.blockZ(Headspace.MAILBOX_Y))).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get());
    }

    public static void drawMailbox(MultiBufferSource buffers, PoseStack pose, float x, float y, float z) {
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
        int column = character * 3 + frame;
        // Giving the LOST DATA (ForestStoryClient): glitching through any of its drawings, pushed aside.
        float[] glitch = ForestStoryClient.mirrorGlitch();
        float aside = 0;
        if (glitch != null) {
            column = (int) glitch[0];
            row = (int) glitch[1];
            aside = glitch[2];
        }
        int fixedColumn = column, fixedRow = row;
        boolean[] mask = THING_MASKS.computeIfAbsent(-1, k -> readMask(MIRROR, 384, 512));
        VertexBuffer mesh = MESHES.computeIfAbsent("mirror:" + column + "," + row, key -> {
            Quads quads = new Quads();
            addPicture(quads, mask, new Pic(fixedColumn * 32, fixedRow * 64, 32, 64, 384, 512), -1, 0, 0);
            return quads.upload();
        });
        if (mesh == null) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        RenderType type = HeadspaceShaders.cutout(MIRROR);
        type.setupRenderState();
        mesh.bind();
        Matrix4f matrix = new Matrix4f(modelView).translate(x, 1, z)
                .rotateY((float) Math.atan2(camera.x - (pos.getX() + x), camera.z - (pos.getZ() + z))).translate(aside, 0, 0);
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
        /** How lit what is added now is (1 as drawn; less, darker: a 3D thing's sides away from the light). */
        float shade = 1;
        /** Each vertex's shade (by vertex: data's size / 5). */
        float[] shades = new float[1024 / 5];

        void add(float x, float y, float z, float u, float v) {
            if (size + 5 > data.length) {
                data = java.util.Arrays.copyOf(data, data.length * 2);
            }
            if (size / 5 >= shades.length) {
                shades = java.util.Arrays.copyOf(shades, shades.length * 2);
            }
            shades[size / 5] = shade;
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
                    int grey = Math.round(Mth.clamp(shades[i / 5], 0, 1) * 255);
                    builder.addVertex(data[i], data[i + 1], data[i + 2]).setColor(grey, grey, grey, 255).setUv(data[i + 3], data[i + 4])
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

    /**
     * Which of a map's tiles a part of it is built with: in the Vast Forest, the map's own (where maps meet, the other's
     * are the other's; trees buried under another map's ground left out); a GLITCH RIFT's (rift/GlitchRift), its shape.
     */
    public interface Tiles {
        boolean own(int tx, int ty);

        /** Whether another map goes on there (no earth drawn down that side). */
        boolean other(int tx, int ty);

        /** Whether the map's index-th thing is left out. */
        boolean buried(int index);

        static Tiles of(int id) {
            return new Tiles() {
                public boolean own(int tx, int ty) {
                    return HsWorld.owns(id, tx, ty);
                }

                public boolean other(int tx, int ty) {
                    return HsWorld.anyone(id, tx, ty);
                }

                public boolean buried(int index) {
                    return Headspace.buried(id, index);
                }
            };
        }
    }

    /** How far below the ground sunk water lies (HsMap.sunk), blocks (just over a whole block's top: a rift's earth is there). */
    private static final float SUNK = 0.96F;

    /**
     * A sunk water tile's banks: on each of its sides where the ground beside it is higher (not sunk too), a face from
     * the water up to it, facing the water: the map's banks' face (HsMap.banksU, in its things atlas), or its sides' one
     * (HsMap.sidesX: its picture's lower part, a block of it), else the playground's cliff. Under a bridge (ground beside
     * it with water moving under it), the bridge's side (HsMap.bridgesU).
     */
    private static void addBanks(HsMap map, Tiles tiles, Quads ground, Quads cliff, Quads banks, float x, float z, int tx, int ty,
                                 float top, float tw, float th, int variant) {
        int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int[] s : sides) {
            int nx = tx + s[0], ny = ty + s[1];
            boolean own = tiles.own(nx, ny);
            if (own && map.sunken(nx, ny)) {
                continue;
            }
            // (Up to its own ground's level: higher ground beside it stands its own sides from there up.)
            float up = 1 + 2 * map.level(tx, ty);
            if (up <= top + 0.01F) {
                continue;
            }
            boolean bridge = own && map.bridgesU >= 0 && HeadspaceGrounds.moving(map, nx, ny, variant) >= 0;
            int pu = bridge ? map.bridgesU : map.banksU, pv = bridge ? map.bridgesV : map.banksV;
            boolean atlas = pu >= 0, pic = !atlas && map.sidesX >= 0;
            Quads q = atlas ? banks : pic ? ground : cliff;
            float wu0, wu1, wv0, wv1;
            if (atlas) {
                wu0 = (pu + 0.5F) / map.atlasWidth;
                wu1 = (pu + T - 0.5F) / map.atlasWidth;
                wv0 = (pv + 0.5F) / map.atlasHeight;
                wv1 = (pv + (up - top) * (T / 2F) - 0.5F) / map.atlasHeight;
            } else {
                wu0 = pic ? (map.sidesX * T + 0.5F) / tw : 0;
                wu1 = pic ? ((map.sidesX + 1) * T - 0.5F) / tw : 1;
                wv1 = pic ? ((map.sidesY + 1) * T - 0.5F) / th : 1;
                wv0 = pic ? wv1 - (up - top) * (T / 2F) / th : 0;
            }
            // (Seen from over the water: west on the left looking north, and so round.)
            if (s[1] == -1) q.upright(x, z, x + 2, z, top, up, wu0, wv0, wu1, wv1);
            if (s[1] == 1) q.upright(x + 2, z + 2, x, z + 2, top, up, wu0, wv0, wu1, wv1);
            if (s[0] == -1) q.upright(x, z + 2, x, z, top, up, wu0, wv0, wu1, wv1);
            if (s[0] == 1) q.upright(x + 2, z, x + 2, z + 2, top, up, wu0, wv0, wu1, wv1);
        }
    }

    /**
     * Whether a tile's own picture is drawn flat on its top and nowhere else (as build draws it: not stairs or what is over
     * them, a cliff's face, a ladder, raised ground's plain grass, a rock's sides, a sheer map's faces): where water may
     * move under it, its ground see-through there (HeadspaceWater).
     */
    static boolean ownPictureFlat(HsMap map, int tx, int ty) {
        char kind = map.kind(tx, ty);
        if (kind == 'l' || kind == 't' || map.sheer) {
            return false;
        }
        return map.level(tx, ty) == 0 || kind != 'r' && kind != 'f' && kind != 'k' && map.grassX < 0;
    }

    /**
     * Coordinates relative to tile (cx, cy)'s corner, and the world's y (the map's own ground at 1); its ground's picture
     * as it is for the variant (HeadspaceGrounds: the FOGGY BRIDGE's pier without some of its walkways).
     */
    private static Chunk build(HsMap map, int cx, int cy, Tiles tiles, int variant) {
        float tw = map.width * T, th = map.height * T;
        float bx = -2 * cx, bz = -2 * cy;
        Quads ground = new Quads(), earth = new Quads(), cliff = new Quads(), dark = new Quads(), water = new Quads(), moving = new Quads();
        // (Sunk water's banks, from the things atlas.)
        Quads banks = new Quads();
        for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
            for (int tx = cx; tx < Math.min(map.width, cx + SIZE); tx++) {
                if (!tiles.own(tx, ty)) {
                    continue;
                }
                float x = bx + 2 * tx, z = bz + 2 * ty;
                float u0 = tx * T / tw, u1 = (tx + 1) * T / tw, v0 = ty * T / th, v1 = (ty + 1) * T / th;
                int level = map.level(tx, ty);
                char kind = map.kind(tx, ty);
                // (Sunk water: a block below the ground, its banks standing round it.)
                boolean sunk = map.sunken(tx, ty);
                float top = 1 + 2 * level - (sunk ? SUNK : 0);
                if (sunk) {
                    addBanks(map, tiles, ground, cliff, banks, x, z, tx, ty, top, tw, th, variant);
                }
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
                    // Its water (or other tiles) moving under it, the same quad (drawn first: the ground over it but where it
                    // is see-through).
                    int movingKind = HeadspaceGrounds.moving(map, tx, ty, variant);
                    if (movingKind >= 0 && ownPictureFlat(map, tx, ty)) {
                        float[] uv = HeadspaceWater.uv(map.id, movingKind);
                        moving.flat(x, z, x + 2, z + 2, top, uv[0], uv[1], uv[2], uv[3]);
                    } else if (HeadspaceGrounds.water(map, tx, ty, variant) && ownPictureFlat(map, tx, ty)) {
                        water.flat(x, z, x + 2, z + 2, top, 0, 0, 1, 1);
                    }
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
                    // (Sheer ones: the map's own wall tile, half a pixel in; or its own sides' face, PYREFLY's.)
                    boolean own = map.sheer && map.wallX >= 0 || map.sidesX >= 0;
                    int ownX = map.sidesX >= 0 ? map.sidesX : map.wallX, ownY = map.sidesX >= 0 ? map.sidesY : map.wallY;
                    Quads side = rock || own ? ground : cliff;
                    float wu0 = rock ? u0 : own ? (ownX * T + 0.5F) / tw : 0, wu1 = rock ? u1 : own ? ((ownX + 1) * T - 0.5F) / tw : 1;
                    float wv0 = rock ? v0 : own ? (ownY * T + 0.5F) / th : 0, wv1 = rock ? v1 : own ? ((ownY + 1) * T - 0.5F) / th : 1;
                    int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    for (int[] s : sides) {
                        int nx = tx + s[0], ny = ty + s[1];
                        // Stairs next to it start a tile lower.
                        // Another map's tile (where maps meet) counts as ground level.
                        int below = !tiles.own(nx, ny) ? 0 : map.kind(nx, ny) == 'r' ? map.level(nx, ny) - 1 : map.level(nx, ny);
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
                    if (!tiles.own(tx, ty)) {
                        continue;
                    }
                    float x = bx + 2 * tx, z = bz + 2 * ty;
                    earth.flat(x, z + 2, x + 2, z, under, wu0, wv0, wu1, wv1);
                    int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
                    for (int[] s : sides) {
                        int nx = tx + s[0], ny = ty + s[1];
                        if (tiles.own(nx, ny) || tiles.other(nx, ny)) {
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
                    && tiles.own(tileX, tileY) && !tiles.buried(index)) {
                int pmask = thing.picket() ? picketMask(map, thing) : 0;
                // (Each of its drawings, if it moves.)
                VertexBuffer[] meshes = new VertexBuffer[thing.frameCount()];
                for (int k = 0; k < meshes.length; k++) {
                    HsMap.Thing drawing = thing.frame(k);
                    meshes[k] = MESHES.computeIfAbsent(map.id + ":" + drawing.u() + "," + drawing.v() + (drawing.picket() ? ":" + pmask : ""), key -> {
                        Quads quads = new Quads();
                        if (drawing.picket()) {
                            addPicket(quads, map, drawing, pmask);
                        } else if (drawing.church()) {
                            Church.build(quads, map, drawing, THING_PIXELS.computeIfAbsent(map.id,
                                    id -> readPixels(texture(id, "_things"), map.atlasWidth, map.atlasHeight)));
                        } else if (drawing.sign()) {
                            addSign(quads, mask, map, drawing);
                        } else if (drawing.stand()) {
                            addStand(quads, mask, map, drawing);
                        } else if (drawing.stage()) {
                            addStage(quads, mask, map, drawing);
                        } else if (drawing.fence()) {
                            addFence(quads, mask, map, drawing);
                        } else if (drawing.stop()) {
                            addStop(quads, mask, map, drawing);
                        } else if (drawing.slide()) {
                            addSlide(quads, mask, map, drawing);
                        } else if (drawing.swing()) {
                            addSwing(quads, mask, map, drawing);
                        } else if (drawing.bars()) {
                            addBars(quads, mask, map, drawing);
                        } else if (drawing.bench()) {
                            addBench(quads, mask, map, drawing);
                        } else if (drawing.table()) {
                            addTable(quads, mask, map, drawing);
                        } else if (drawing.ladder()) {
                            addTallLadder(quads, mask, map, drawing);
                        } else if (drawing.pierLadder()) {
                            addPierLadder(quads, map, drawing);
                        } else {
                            addThing(quads, mask, map, drawing, -drawing.w() / PX / 2, 0, 0);
                        }
                        return quads.upload();
                    });
                    if (meshes[k] == null) {
                        meshes[k] = meshes[0];
                    }
                }
                if (meshes[0] != null) {
                    standing.add(new Standing(meshes, thing, bx + (thing.left() + thing.w() / 2F) / PX,
                            1 + 2 * map.level(tileX, tileY) + (thing.sky() ? SKY_HEIGHT : 0), bz + thing.planeZ() / PX, thing.fixed() && !thing.sky()));
                }
            }
        }
        // Fewer binds: the same pictures together.
        standing.sort(java.util.Comparator.comparingInt(s -> System.identityHashCode(s.meshes[0])));
        // (Their fog by how far from the camera: HeadspaceShaders.)
        List<Part> parts = new ArrayList<>();
        VertexBuffer wt = water.upload();
        if (wt != null) parts.add(new Part(HeadspaceShaders.cutout(HeadspaceWater.texture()), wt));
        VertexBuffer mv = moving.upload();
        if (mv != null) parts.add(new Part(HeadspaceShaders.cutout(HeadspaceWater.movingTexture(map.id)), mv));
        VertexBuffer g = ground.upload();
        if (g != null) parts.add(new Part(HeadspaceShaders.cutout(HeadspaceGrounds.of(map, variant)), g));
        VertexBuffer e = earth.upload();
        if (e != null) parts.add(new Part(HeadspaceShaders.cutout(EARTH), e));
        VertexBuffer c = cliff.upload();
        if (c != null) parts.add(new Part(HeadspaceShaders.cutout(CLIFF), c));
        VertexBuffer d = dark.upload();
        if (d != null) parts.add(new Part(HeadspaceShaders.cutout(DARKNESS), d));
        VertexBuffer bk = banks.upload();
        if (bk != null) parts.add(new Part(HeadspaceShaders.cutout(texture(map.id, "_things")), bk));
        return new Chunk(parts, HeadspaceShaders.cutout(texture(map.id, "_things")), standing);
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
        // (BLACK SPACE's PLAYGROUND has the same picture cut close: 19 rows less over it.)
        int sy = t.h() == 96 ? 0 : -19;
        int n = 16;
        for (int i = 0; i < n; i++) {
            float f0 = (float) i / n, f1 = (float) (i + 1) / n;
            float x0 = xEnd + (xTop - xEnd) * f0, x1 = xEnd + (xTop - xEnd) * f1;
            float y0 = 0.15F + (topY - 0.15F) * f0 * f0, y1 = 0.15F + (topY - 0.15F) * f1 * f1;
            float lo = Math.min(y0, y1), hi = Math.max(y0, y1);
            box(q, map, t, 38, 40 + sy, x0, lo, -half + 0.08F, x1, hi + 0.05F, half - 0.08F);
            box(q, map, t, 34, 40 + sy, x0, lo, -half, x1, hi + 0.25F, -half + 0.08F);
            box(q, map, t, 34, 40 + sy, x0, lo, half - 0.08F, x1, hi + 0.25F, half);
        }
        box(q, map, t, 45, 23 + sy, xTop, topY - 0.1F, -half, xTop + 0.45F, topY + 0.05F, half);
        for (float z : new float[]{-half, half - 0.1F}) {
            box(q, map, t, 59, 50 + sy, xTop + 0.35F, 0, z, xTop + 0.45F, topY + 0.6F, z + 0.1F);
        }
        for (float y = 0.4F; y < topY; y += 0.45F) {
            box(q, map, t, 52, 52 + sy, xTop + 0.37F, y, -half, xTop + 0.43F, y + 0.06F, half);
        }
    }

    /**
     * The swings as a swing set: a top bar on two A-shaped pairs of legs, and two seats on their ropes, in the colours
     * of OMORI's picture of them (DW_Playground_NPCs: its bar, its legs, its ropes, its yellow seats).
     */
    private static void addSwing(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float half = 2.8F, high = 3.2F, spread = 1.1F, thick = 0.14F;
        // (BLACK SPACE's PLAYGROUND has the same picture cut close: 16 columns and 43 rows less round it.)
        int sx = t.w() == 128 ? 0 : -16, sy = t.h() == 96 ? 0 : -43;
        box(q, map, t, 40 + sx, 45 + sy, -half - 0.1F, high, -thick / 2, half + 0.1F, high + thick, thick / 2);
        for (float x : new float[]{-half, half - thick}) {
            for (float dz : new float[]{-spread, spread}) {
                // A leg leaning from the ground out there up to the bar's end: one slanted beam, outlined.
                slanted(q, map, t, 19 + sx, 60 + sy, x, x + thick, 0, high, dz, 0, thick / 2);
            }
        }
        for (float cx : new float[]{-1.3F, 1.3F}) {
            box(q, map, t, 45 + sx, 83 + sy, cx - 0.7F, 0.55F, -0.25F, cx + 0.7F, 0.65F, 0.25F);
            for (float rx : new float[]{cx - 0.65F, cx + 0.6F}) {
                box(q, map, t, 35 + sx, 60 + sy, rx, 0.65F, -0.03F, rx + 0.05F, high, 0.03F);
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

    /**
     * NORTH COAST's pier ladder (HsMap.Thing.pierLadder, 15 x 14: two rails with rounded tops, two rungs): against the
     * pier's end (its plane), its rails standing up over the planks as drawn and going on down into the sea, its rungs
     * between them, a third under the water; in the colours of OMORI's picture of it.
     */
    private static void addPierLadder(Quads q, HsMap map, HsMap.Thing t) {
        float left = -t.w() / PX / 2, rail = 3 / PX, z0 = -rail, z1 = 0, top = t.h() / PX, cap = 3 / PX, deep = -1.5F;
        for (float x : new float[]{left + 0.5F / PX, left + (t.w() - 3.5F) / PX}) {
            box(q, map, t, 1, 6, x, deep, z0, x + rail, top - cap, z1);
            box(q, map, t, 1, 1, x, top - cap, z0, x + rail, top, z1);
        }
        // (Its rungs' middles: the picture's rows 4 and 11, as high over the planks as drawn.)
        for (float y : new float[]{(t.h() - 4.5F) / PX, (t.h() - 11.5F) / PX, -0.4F}) {
            box(q, map, t, 6, 4, left + 3.5F / PX, y - 1 / PX, z0 + 0.5F / PX, left + (t.w() - 3.5F) / PX, y + 1 / PX, z1 - 0.5F / PX);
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
        int aw = map.atlasWidth, ah = map.atlasHeight, skirt = 19, top = HsMap.STAND_TOP_ROWS, sign = 37;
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

    // ---------------------------------------------------------------- SNOWY HILL's church, in 3D

    /**
     * SNOWY HILL's church (map 455, at the top of the hill; its picture, 384 x 359, a thing of style 17), built in 3D
     * out of that picture: its hall (its front the picture's, windows and all; its sides and back of its white boards,
     * a window or two along them; its gables), its roof (its shingles, overhanging), the porch before its doors (the
     * picture's, with its little roof), the landing and steps up to them, its tower on the ridge (the picture's belfry
     * all round) and its spire; the hedges along its front, the four little statues before them and the two snowy
     * pines beside it cut out of the picture and given depth. Laid out on the map's tiles: the doors where OMORI's are
     * (the door at 19, 12), the landing on the row before them (where the crown lies), the statues on theirs.
     * <p>
     * Its own space: x east from the picture's middle, y up from the ground, z south from where it stands (its foot,
     * the steps' bottom); blocks.
     */
    private static final class Church {

        /** The picture's middle (x) and the facade's foot (where y = 0 is on it), its pixels. */
        private static final float MID_X = 192, FOOT_Y = 300;
        /** The hall: half its width, its eaves, its ridge, its front and back. */
        private static final float HALF = 7.375F, EAVE = 4.875F, RIDGE = 8.75F, FRONT = -5.0F, BACK = -9.8F;
        /** The porch: half its width, its front, its eaves, its ridge; the landing's height. */
        private static final float PORCH_HALF = 2.625F, PORCH_FRONT = -3.375F, PORCH_EAVE = 5.6F, PORCH_RIDGE = 6.85F, LANDING = HsMap.LANDING_HEIGHT;
        /** The landing and steps: half their width; where the steps start (their foot is at z 0). */
        private static final float STEPS_HALF = 2.125F, STEPS_TOP = -1.375F;
        /** The tower: half its width, its front, the bottom of its belfry, its top; the spire's apex. */
        private static final float TOWER_HALF = 1.75F, TOWER_FRONT = -5.9F, BELFRY = 8.9F, TOWER_TOP = 11.9F, APEX = 16.1F;
        /** The pines' fronts: the north edge of the ways beside the church (OMORI's row 10, as drawn standing on it). */
        private static final float PINES = -9.4F;

        private final Quads q;
        private final HsMap map;
        private final HsMap.Thing t;
        private final int[] pixels;

        private Church(Quads q, HsMap map, HsMap.Thing t, int[] pixels) {
            this.q = q;
            this.map = map;
            this.t = t;
            this.pixels = pixels;
        }

        /** A patch of the picture repeated over a surface: its pixels (x, y, w, h), so many blocks across. */
        private record Patch(int x, int y, int w, int h, float blocks) {
        }

        /** White boards; shingles; the steps' treads and risers; the plinth; the trim. */
        private static final Patch BOARDS = new Patch(78, 240, 16, 16, 1), SHINGLES = new Patch(72, 164, 32, 32, 2);
        private static final int[] TREAD = {190, 330}, RISER = {190, 334}, PLINTH = {60, 300}, TRIM = {86, 248}, DARK = {150, 320};

        static void build(Quads q, HsMap map, HsMap.Thing t, int[] pixels) {
            new Church(q, map, t, pixels).build();
        }

        private float u(float x) {
            return (t.u() + x) / map.atlasWidth;
        }

        private float v(float y) {
            return (t.v() + y) / map.atlasHeight;
        }

        private void build() {
            float slope = (RIDGE - EAVE) / HALF;
            // The hall's front: the picture's, either side of the porch, up to the gable; boards behind the porch.
            q.shade = 1;
            facadePart(-HALF, -PORCH_HALF);
            facadePart(PORCH_HALF, HALF);
            boards((a, y) -> new float[]{a, y, FRONT + 0.001F}, -PORCH_HALF, PORCH_HALF, 0, a -> RIDGE - Math.abs(a) * slope);
            // Its sides, the light from the south-west: boards, two windows along each.
            q.shade = 0.84F;
            boards((a, y) -> new float[]{-HALF, y, a}, BACK, FRONT, 0, a -> EAVE);
            q.shade = 0.72F;
            boards((a, y) -> new float[]{HALF, y, a}, BACK, FRONT, 0, a -> EAVE);
            for (float z : new float[]{-6.3F, -8.5F}) {
                q.shade = 0.84F;
                picture(-HALF - 0.02F, z + 0.7F, -HALF - 0.02F, z - 0.7F, 0.7F, 4.2F, 102, 208, 134, 297);
                q.shade = 0.72F;
                picture(HALF + 0.02F, z - 0.7F, HALF + 0.02F, z + 0.7F, 0.7F, 4.2F, 102, 208, 134, 297);
            }
            // Its back, a gable as the front's.
            q.shade = 0.62F;
            boards((a, y) -> new float[]{a, y, BACK}, -HALF, HALF, 0, a -> RIDGE - Math.abs(a) * slope);
            // The roof: shingles over it all, a little over its walls; white edges along its gables, dark under it.
            roof(HALF + 0.5F, slope, EAVE, RIDGE, FRONT + 0.3F, BACK - 0.3F, 0.22F);
            // The tower on the ridge: the picture's belfry on all its sides, boards under it (in the roof); its spire.
            tower();
            // The porch: its front the picture's (its doors, its little gable), boards at its sides, its own roof.
            q.shade = 1;
            picture(-PORCH_HALF, PORCH_FRONT, PORCH_HALF, PORCH_FRONT, LANDING, PORCH_EAVE, 150, 245, 234, 322);
            boards((a, y) -> new float[]{a, y, PORCH_FRONT}, -PORCH_HALF, PORCH_HALF, 0, a -> LANDING);
            float porchSlope = (PORCH_RIDGE - PORCH_EAVE) / PORCH_HALF;
            facadeGable();
            q.shade = 0.84F;
            boards((a, y) -> new float[]{-PORCH_HALF, y, a}, FRONT, PORCH_FRONT, 0, a -> PORCH_EAVE);
            q.shade = 0.72F;
            boards((a, y) -> new float[]{PORCH_HALF, y, a}, FRONT, PORCH_FRONT, 0, a -> PORCH_EAVE);
            roof(PORCH_HALF + 0.2F, porchSlope, PORCH_EAVE, PORCH_RIDGE, PORCH_FRONT + 0.2F, FRONT, 0.16F);
            // The landing before the doors and the steps up to it (OMORI's three).
            q.shade = 1;
            slab(-STEPS_HALF, STEPS_TOP - 2, STEPS_HALF, STEPS_TOP, 0, LANDING, TREAD, RISER);
            for (int i = 0; i < 3; i++) {
                float front = STEPS_TOP * i / 3, top = LANDING * (i + 1) / 3;
                slab(-STEPS_HALF, STEPS_TOP, STEPS_HALF, front, 0, top, TREAD, RISER);
            }
            // The plinth along its front, the hedges on it, the statues before them.
            slab(-HALF - 1, FRONT, HALF + 1, -3.45F, 0, 0.12F, PLINTH, PLINTH);
            java.util.function.IntPredicate hedge = c -> (c >>> 24) >= 128 && luma(c) < 200;
            for (int[] h : new int[][]{{66, 150}, {234, 318}}) {
                cutout(h[0], 294, h[1], 318, hedge, false, (h[0] - MID_X) / PX, 0.1F, -3.55F, 1.35F);
            }
            for (int x : new int[]{104, 136, 234, 266}) {
                cutout(x, 302, x + 24, 336, this::statue, true, (x - MID_X) / PX, 0, -2.2F, 0.45F);
            }
            // The snowy pines either side of it, at the back of the ways beside it (not in them).
            java.util.function.IntPredicate drawn = c -> (c >>> 24) >= 128;
            cutout(2, 146, 64, 212, drawn, false, (2 - MID_X) / PX, 0, PINES, 0.4F);
            cutout(322, 146, 384, 212, drawn, false, (322 - MID_X) / PX, 0, PINES, 0.4F);
            q.shade = 1;
        }

        /** A part of the hall's front (x0..x1), the picture's, up to its gable. */
        private void facadePart(float x0, float x1) {
            float slope = (RIDGE - EAVE) / HALF;
            float y0 = RIDGE - Math.abs(x0) * slope, y1 = RIDGE - Math.abs(x1) * slope;
            float X0 = MID_X + x0 * PX, X1 = MID_X + x1 * PX;
            q.add(x0, 0, FRONT, u(X0), v(FOOT_Y));
            q.add(x1, 0, FRONT, u(X1), v(FOOT_Y));
            q.add(x1, y1, FRONT, u(X1), v(FOOT_Y - y1 * PX));
            q.add(x0, y0, FRONT, u(X0), v(FOOT_Y - y0 * PX));
        }

        /** The porch's little gable over its front (the picture's, its white trim), as far up as its ridge. */
        private void facadeGable() {
            float topY = 245 - (PORCH_RIDGE - PORCH_EAVE) * PX;
            q.add(-PORCH_HALF, PORCH_EAVE, PORCH_FRONT, u(150), v(245));
            q.add(PORCH_HALF, PORCH_EAVE, PORCH_FRONT, u(234), v(245));
            q.add(0, PORCH_RIDGE, PORCH_FRONT, u(MID_X), v(topY));
            q.add(0, PORCH_RIDGE, PORCH_FRONT, u(MID_X), v(topY));
        }

        /** A rectangle of the picture (X0, Y0 to X1, Y1) upright from (x0, z0) to (x1, z1), y0..y1. */
        private void picture(float x0, float z0, float x1, float z1, float y0, float y1, float X0, float Y0, float X1, float Y1) {
            q.upright(x0, z0, x1, z1, y0, y1, u(X0), v(Y0), u(X1), v(Y1));
        }

        /** Where a wall's (a, y) is. */
        private interface Place {
            float[] at(float a, float y);
        }

        /**
         * A wall of white boards from a0 to a1 along it, from y0 up to its top there (straight or a gable): the patch
         * once a block, cut along its top.
         */
        private void boards(Place place, float a0, float a1, float y0, java.util.function.DoubleUnaryOperator top) {
            Patch p = BOARDS;
            float size = p.blocks();
            float high = 0;
            for (float a = a0; a <= a1; a += 0.25F) high = Math.max(high, (float) top.applyAsDouble(a));
            for (float ca0 = a0; ca0 < a1 - 0.001F; ca0 += size) {
                float ca1 = Math.min(a1, ca0 + size);
                for (float cy0 = y0; cy0 < high - 0.001F; cy0 += size) {
                    float cy1 = cy0 + size;
                    float tl = Math.min(cy1, (float) top.applyAsDouble(ca0)), tr = Math.min(cy1, (float) top.applyAsDouble(ca1));
                    if (tl <= cy0 + 0.001F && tr <= cy0 + 0.001F) continue;
                    tl = Math.max(tl, cy0);
                    tr = Math.max(tr, cy0);
                    vertex(place.at(ca0, cy0), p, 0, 0);
                    vertex(place.at(ca1, cy0), p, ca1 - ca0, 0);
                    vertex(place.at(ca1, tr), p, ca1 - ca0, tr - cy0);
                    vertex(place.at(ca0, tl), p, 0, tl - cy0);
                }
            }
        }

        /** A vertex of a patch, (da, dy) blocks into it from its picture's bottom left. */
        private void vertex(float[] at, Patch p, float da, float dy) {
            q.add(at[0], at[1], at[2], u(p.x() + da / p.blocks() * p.w()), v(p.y() + p.h() - dy / p.blocks() * p.h()));
        }

        /**
         * A gable roof: its eaves half apart either side of x 0 at {@code eave} less the overhang's drop, its ridge at
         * x 0, from z0 to z1 (south to north); shingles over it, its edges white, dark under it, so thick.
         */
        private void roof(float half, float slope, float eave, float ridge, float z0, float z1, float thick) {
            float low = ridge - half * slope;
            for (int side = -1; side <= 1; side += 2) {
                float s = side;
                q.shade = side < 0 ? 0.95F : 0.78F;
                shingles(new float[]{s * half, low, z0}, new float[]{0, ridge, z0}, new float[]{0, ridge, z1}, new float[]{s * half, low, z1});
                // Under it.
                q.shade = 0.42F;
                shingles(new float[]{s * half, low - thick, z0}, new float[]{0, ridge - thick, z0}, new float[]{0, ridge - thick, z1},
                        new float[]{s * half, low - thick, z1});
                // Its edges: along the eave dark, along the gables (front and back) the white trim.
                q.shade = 0.6F;
                texel(DARK, new float[]{s * half, low, z0}, new float[]{s * half, low, z1}, new float[]{s * half, low - thick, z1},
                        new float[]{s * half, low - thick, z0});
                q.shade = 1;
                for (float z : new float[]{z0, z1}) {
                    texel(TRIM, new float[]{s * half, low, z}, new float[]{0, ridge, z}, new float[]{0, ridge - thick, z},
                            new float[]{s * half, low - thick, z});
                }
            }
        }

        /** Shingles over a sloping quad (a, b along its eave to its ridge... a eave south, b ridge south, c ridge north, d eave north). */
        private void shingles(float[] a, float[] b, float[] c, float[] d) {
            Patch p = SHINGLES;
            float along = dist(a, b), across = dist(a, d);
            int ns = Math.max(1, (int) Math.ceil(along / p.blocks() - 0.01F)), nt = Math.max(1, (int) Math.ceil(across / p.blocks() - 0.01F));
            for (int i = 0; i < ns; i++) {
                float s0 = i * p.blocks() / along, s1 = Math.min(1, (i + 1) * p.blocks() / along);
                for (int j = 0; j < nt; j++) {
                    float t0 = j * p.blocks() / across, t1 = Math.min(1, (j + 1) * p.blocks() / across);
                    // (The patch's top toward the ridge.)
                    float pu0 = p.x(), pu1 = p.x() + (t1 - t0) * across / p.blocks() * p.w();
                    float pv1 = p.y() + p.h(), pv0 = pv1 - (s1 - s0) * along / p.blocks() * p.h();
                    float[] p00 = lerp(a, b, c, d, s0, t0), p10 = lerp(a, b, c, d, s1, t0), p11 = lerp(a, b, c, d, s1, t1), p01 = lerp(a, b, c, d, s0, t1);
                    q.add(p00[0], p00[1], p00[2], u(pu0), v(pv1));
                    q.add(p10[0], p10[1], p10[2], u(pu0), v(pv0));
                    q.add(p11[0], p11[1], p11[2], u(pu1), v(pv0));
                    q.add(p01[0], p01[1], p01[2], u(pu1), v(pv1));
                }
            }
        }

        /** The point s along a to b (and d to c), t along a to d. */
        private static float[] lerp(float[] a, float[] b, float[] c, float[] d, float s, float t) {
            float[] out = new float[3];
            for (int k = 0; k < 3; k++) {
                float south = a[k] + (b[k] - a[k]) * s, north = d[k] + (c[k] - d[k]) * s;
                out[k] = south + (north - south) * t;
            }
            return out;
        }

        private static float dist(float[] a, float[] b) {
            return (float) Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
        }

        /** A quad all one colour (a pixel of the picture). */
        private void texel(int[] at, float[] a, float[] b, float[] c, float[] d) {
            float tu = u(at[0] + 0.5F), tv = v(at[1] + 0.5F);
            for (float[] p : new float[][]{a, b, c, d}) {
                q.add(p[0], p[1], p[2], tu, tv);
            }
        }

        /** A box x0..x1, y0..y1, z0..z1 (z0 north): its top one colour, its sides another. */
        private void slab(float x0, float z0, float x1, float z1, float y0, float y1, int[] top, int[] side) {
            float shade = q.shade;
            texel(top, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1});
            texel(side, new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1});
            q.shade = shade * 0.8F;
            texel(side, new float[]{x0, y0, z0}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x0, y1, z0});
            texel(side, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0});
            q.shade = shade * 0.65F;
            texel(side, new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x0, y1, z0});
            q.shade = shade;
        }

        /** The tower: its belfry (the picture's, on all four sides) over boards, down into the roof; its spire. */
        private void tower() {
            float x0 = -TOWER_HALF, x1 = TOWER_HALF, zf = TOWER_FRONT, zb = TOWER_FRONT - 2 * TOWER_HALF, low = EAVE + 1.2F;
            float[][] sides = {{x0, zf, x1, zf, 1}, {x1, zb, x0, zb, 0.62F}, {x0, zb, x0, zf, 0.84F}, {x1, zf, x1, zb, 0.72F}};
            for (float[] s : sides) {
                q.shade = s[4];
                picture(s[0], s[1], s[2], s[3], BELFRY, TOWER_TOP, 165, 78, 221, 126);
                float length = 2 * TOWER_HALF;
                boards((a, y) -> new float[]{s[0] + (s[2] - s[0]) * a / length, y, s[1] + (s[3] - s[1]) * a / length}, 0, length, low, a -> BELFRY);
            }
            // Its spire: a skirt a little wider than the tower, then on up to its point.
            float cz = (zf + zb) / 2, skirt = TOWER_HALF + 0.45F, waist = TOWER_HALF * 0.75F, waistY = TOWER_TOP + 1.3F;
            q.shade = 0.5F;
            texel(DARK, new float[]{-skirt, TOWER_TOP, cz - skirt}, new float[]{skirt, TOWER_TOP, cz - skirt},
                    new float[]{skirt, TOWER_TOP, cz + skirt}, new float[]{-skirt, TOWER_TOP, cz + skirt});
            float[][] corners = {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}};
            float[] shades = {1, 0.72F, 0.62F, 0.84F};
            for (int i = 0; i < 4; i++) {
                float[] c0 = corners[i], c1 = corners[(i + 1) % 4];
                q.shade = shades[i] * 0.9F;
                shinglesQuad(new float[]{c0[0] * skirt, TOWER_TOP, cz + c0[1] * skirt}, new float[]{c1[0] * skirt, TOWER_TOP, cz + c1[1] * skirt},
                        new float[]{c1[0] * waist, waistY, cz + c1[1] * waist}, new float[]{c0[0] * waist, waistY, cz + c0[1] * waist});
                shinglesQuad(new float[]{c0[0] * waist, waistY, cz + c0[1] * waist}, new float[]{c1[0] * waist, waistY, cz + c1[1] * waist},
                        new float[]{0, APEX, cz}, new float[]{0, APEX, cz});
            }
            q.shade = 1;
        }

        /** A quad of shingles, the patch once over it (a, b its bottom edge; c, d its top). */
        private void shinglesQuad(float[] a, float[] b, float[] c, float[] d) {
            Patch p = SHINGLES;
            q.add(a[0], a[1], a[2], u(p.x()), v(p.y() + p.h()));
            q.add(b[0], b[1], b[2], u(p.x() + p.w()), v(p.y() + p.h()));
            q.add(c[0], c[1], c[2], u(p.x() + p.w()), v(p.y()));
            q.add(d[0], d[1], d[2], u(p.x()), v(p.y()));
        }

        /** Light (0 to 255) of an ARGB pixel. */
        private static int luma(int c) {
            return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
        }

        /** A pixel of a statue (light) or its outline (dark, beside light). */
        private boolean statue(int c) {
            return (c >>> 24) >= 128 && luma(c) >= 90;
        }

        /**
         * A part of the picture (X0, Y0 to X1, Y1) cut out where {@code keep} says (and, for statues, their outline
         * round it), standing with its bottom at y0, its front at z, so deep: its front and back the picture, its sides
         * the colour at its edges.
         */
        private void cutout(int X0, int Y0, int X1, int Y1, java.util.function.IntPredicate keep, boolean outline, float left, float y0,
                            float z, float depth) {
            int w = X1 - X0, h = Y1 - Y0;
            boolean[] in = new boolean[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    in[y * w + x] = keep.test(pixel(X0 + x, Y0 + y));
                }
            }
            if (outline) {
                // (The dark outline round what is kept, if drawn there.)
                boolean[] grown = in.clone();
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        if (in[y * w + x] || (pixel(X0 + x, Y0 + y) >>> 24) < 128) continue;
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            int nx = x + d[0], ny = y + d[1];
                            if (nx >= 0 && ny >= 0 && nx < w && ny < h && in[ny * w + nx] && luma(pixel(X0 + x, Y0 + y)) < 70) {
                                grown[y * w + x] = true;
                            }
                        }
                    }
                }
                in = grown;
            }
            float front = z, back = z - depth, shade = q.shade;
            for (int y = 0; y < h; y++) {
                float yt = y0 + (h - y) / PX, yb = yt - 1 / PX;
                int x = 0;
                while (x < w) {
                    if (!in[y * w + x]) {
                        x++;
                        continue;
                    }
                    int end = x;
                    while (end + 1 < w && in[y * w + end + 1]) end++;
                    float xl = left + x / PX, xr = left + (end + 1) / PX;
                    q.shade = shade;
                    q.upright(xl, front, xr, front, yb, yt, u(X0 + x), v(Y0 + y), u(X0 + end + 1), v(Y0 + y + 1));
                    q.shade = shade * 0.62F;
                    q.upright(xr, back, xl, back, yb, yt, u(X0 + end + 1), v(Y0 + y), u(X0 + x), v(Y0 + y + 1));
                    x = end + 1;
                }
                for (x = 0; x < w; x++) {
                    if (!in[y * w + x]) continue;
                    float xl = left + x / PX, xr = xl + 1 / PX, cu = u(X0 + x + 0.5F), cv = v(Y0 + y + 0.5F);
                    q.shade = shade * 0.8F;
                    if (x == 0 || !in[y * w + x - 1]) q.upright(xl, back, xl, front, yb, yt, cu, cv, cu, cv);
                    if (x == w - 1 || !in[y * w + x + 1]) q.upright(xr, front, xr, back, yb, yt, cu, cv, cu, cv);
                    q.shade = shade;
                    if (y == 0 || !in[(y - 1) * w + x]) q.flat(xl, back, xr, front, yt, cu, cv, cu, cv);
                    q.shade = shade * 0.5F;
                    if (y == h - 1 || !in[(y + 1) * w + x]) q.flat(xl, back, xr, front, yb, cu, cv, cu, cv);
                }
            }
            q.shade = shade;
        }

        private int pixel(int x, int y) {
            int ax = t.u() + x, ay = t.v() + y;
            return ax < 0 || ay < 0 || ax >= map.atlasWidth || ay >= map.atlasHeight ? 0 : pixels[ay * map.atlasWidth + ax];
        }
    }

    /** A things atlas's pixels (ARGB), for what is cut out of it by colour (Church). */
    private static final Map<Integer, int[]> THING_PIXELS = new HashMap<>();

    private static int[] readPixels(ResourceLocation texture, int w, int h) {
        int[] pixels = new int[w * h];
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isPresent()) {
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < Math.min(h, image.getHeight()); y++) {
                    for (int x = 0; x < Math.min(w, image.getWidth()); x++) {
                        // (NativeImage: ABGR.)
                        int c = image.getPixelRGBA(x, y);
                        pixels[y * w + x] = c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255;
                    }
                }
            } catch (Exception e) {
                LogUtils.getLogger().warn("Couldn't read {}", texture, e);
            }
        }
        return pixels;
    }

    /** A picture u, v, w, h in a texture aw x ah. */
    private record Pic(int u, int v, int w, int h, int aw, int ah) {
    }

    private static void addThing(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t, float left, float z, float y0) {
        addPicture(quads, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), left, z, y0);
    }

    /**
     * The ladder up to OTHERWORLD (map 117), twice as tall as its picture (Headspace.TALL_LADDER): its picture, and over
     * it its rungs going on as they are drawn (its picture's top, every HsMap.LADDER_RUNGS px the same, without its feet).
     */
    private static void addTallLadder(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t) {
        float left = -t.w() / PX / 2;
        addThing(quads, mask, map, t, left, 0, 0);
        int rungs = HsMap.LADDER_RUNGS, more = t.h() * (com.omori.omorimod.headspace.Headspace.TALL_LADDER - 1);
        // (The picture's last rows are its feet: only whole repeats of the rows over them.)
        int body = (t.h() - rungs) / rungs * rungs;
        for (float y = t.h(); more > 0; ) {
            int h = Math.min(body, more);
            addPicture(quads, mask, new Pic(t.u(), t.v() + body - h, t.w(), h, map.atlasWidth, map.atlasHeight), left, 0, y / PX);
            y += h;
            more -= h;
        }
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

    static boolean[] readMask(ResourceLocation texture, int w, int h) {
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

    /** One map's heights changed (the LEVEL WAND: client/LevelWandClient): its parts built again as they are drawn. */
    public static void forgetMap(int id) {
        var it = CHUNKS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if ((e.getKey() >> 44) != id) continue;
            for (Part part : e.getValue().ground) {
                part.buffer.close();
            }
            it.remove();
        }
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
        THING_PIXELS.clear();
    }

    /** The anchor is under the floor; its part of the map is above (the ladder to OTHERWORLD goes 120 blocks up). */
    @Override
    public AABB getRenderBoundingBox(HsAnchorBlockEntity entity) {
        BlockPos pos = entity.getBlockPos();
        return new AABB(pos.getX() - 6, -30, pos.getZ() - 6, pos.getX() + 2 * SIZE + 6, 140, pos.getZ() + 2 * SIZE + 6);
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
