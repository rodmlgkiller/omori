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
import com.omori.omorimod.headspace.HsBuilt;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.StopParts;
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

import javax.annotation.Nullable;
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

    /** How long a frame goes on building parts not built yet (nanoseconds; one at least): the rest, the next ones. */
    private static final long BUILD_NANOS = 6_000_000;
    private static long building;

    /** The map the camera is on worked out again (the level drawn from another camera this frame: TvFeed). */
    static void forgetViewer() {
        viewerFrame = -1;
    }

    /**
     * Whether map id isn't drawn: not there yet (ForestSegments), or for whoever is on the other side (on the beach, the
     * PYREFLY FOREST; and back), or up past it (the RECITAL STAGE, from the layers its staircase goes through).
     */
    private static boolean hidden(int id) {
        Minecraft mc = Minecraft.getInstance();
        long frame = mc.getFrameTimeNs();
        if (frame != viewerFrame) {
            viewerFrame = frame;
            building = 0;
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            viewerMap = Headspace.mapAt(camera.x, camera.y, camera.z);
        }
        // (A part of the forest not there yet, ForestSegments: never drawn.)
        return !com.omori.omorimod.headspace.ForestSegments.clientOpen(id) || beach(viewerMap) && pyrefly(id) || pyrefly(viewerMap) && beach(id)
                || id == Headspace.RECITAL_STAGE && com.omori.omorimod.client.stairs.HandStairsClient.aloft();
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

    /**
     * A part of a map: its ground, its things (they turn to the camera), and its model's lights if it has any (HsBuilt.glow:
     * see-through, drawn after everything: drawLate), else null.
     */
    private record Chunk(List<Part> ground, RenderType things, List<Standing> standing, Part glow) {
    }

    /** A part's lights, where it is drawn this frame. */
    private record Late(Part part, Matrix4f modelView) {
    }

    /** The lights of the parts drawn this frame (drawLate). */
    private static final List<Late> LATE = new ArrayList<>();

    private static final Map<Long, Chunk> CHUNKS = new HashMap<>();
    /** Each thing's picture with its depth, once per map: "map:u,v". */
    private static final Map<String, VertexBuffer> MESHES = new HashMap<>();
    private static final Map<String, boolean[]> THING_MASKS = new HashMap<>();
    /** Each things' atlas's texel nearest OMORI's outline purple (#6C0EFF): the outlines' colour. */
    private static final Map<ResourceLocation, int[]> DARK = new HashMap<>();
    /** Things further than this aren't drawn (blocks). */
    private static final double THING_DISTANCE = 112;
    /** How high clouds float over the ground (blocks). */
    private static final float SKY_HEIGHT = 9;

    private static ResourceLocation texture(String id, String kind) {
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
                HsMap map = com.omori.omorimod.headspace.BasilStage.seen(id);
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
        drawLate();
        DRAWN.clear();
    }

    /**
     * The lights of the parts drawn this frame (the OLD SHOE's cave's beams and pools of light): see-through, so after
     * everything of the maps is drawn, over it all (HeadspaceShaders.translucent writes no depth: they blend in any order).
     */
    private static void drawLate() {
        for (Late late : LATE) {
            late.part.type.setupRenderState();
            late.part.buffer.bind();
            late.part.buffer.drawWithShader(late.modelView, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            late.part.type.clearRenderState();
        }
        LATE.clear();
    }

    private static long key(int id, int variant, int cx, int cy) {
        return ((long) id << 44) | ((long) variant << 40) | ((long) (cx & 0xFFFFF) << 20) | (cy & 0xFFFFF);
    }

    /** Whether the parts of a map that near a place of it (blocks) have all been built: there to be seen from then on. */
    public static boolean built(int id, Vec3 at, double near) {
        HsMap map = com.omori.omorimod.headspace.BasilStage.seen(id);
        HsWorld.Placement place = HsWorld.placement(id);
        for (int cy = 0; cy < map.height; cy += SIZE) {
            for (int cx = 0; cx < map.width; cx += SIZE) {
                int x = place.blockX(cx), z = place.blockZ(cy);
                double dx = Math.max(Math.max(x - at.x, at.x - (x + 2 * SIZE)), 0), dz = Math.max(Math.max(z - at.z, at.z - (z + 2 * SIZE)), 0);
                if (dx * dx + dz * dz < near * near && !CHUNKS.containsKey(key(id, FoggyPierClient.variant(id, cx, cy), cx, cy))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The part of a map whose anchor is at pos (pose at pos). */
    private static void drawPart(BlockPos pos, PoseStack pose, MultiBufferSource buffers) {
        int id = Headspace.anchorMap(pos.getY());
        if (id < 0 || hidden(id)) {
            return;
        }
        HsMap map = com.omori.omorimod.headspace.BasilStage.seen(id);
        HsWorld.Placement at = HsWorld.placement(id);
        int cx = (pos.getX() - at.blockX(0)) / 2, cy = (pos.getZ() - at.blockZ(0)) / 2;
        // (Built as it is for the player now: the FOGGY BRIDGE's pier with or without its walkways that come and go.)
        int variant = FoggyPierClient.variant(id, cx, cy);
        long key = key(id, variant, cx, cy);
        Chunk chunk = CHUNKS.get(key);
        if (chunk == null) {
            // (All the parts in sight built in one frame froze it, walking into the forest: a few a frame.)
            if (building >= BUILD_NANOS || !HeadspaceGrounds.ready(map, variant)) {
                return;
            }
            long start = System.nanoTime();
            chunk = build(map, cx, cy, Tiles.of(map.id), variant, start + BUILD_NANOS - building);
            building += System.nanoTime() - start;
            if (chunk == null) {
                return;
            }
            CHUNKS.put(key, chunk);
        }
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
                // (INCUBATION CHAMBER's bodies: eaten, or coming up out of the ground.)
                float sunk = id == com.omori.omorimod.crawler.CrawlerFight.MAP ? com.omori.omorimod.client.crawler.CrawlerClient.sunk(thing.thing) : 0;
                if (Float.isNaN(sunk)) {
                    continue;
                }
                VertexBuffer mesh = thing.mesh();
                if (bound != mesh) {
                    mesh.bind();
                    bound = mesh;
                }
                Matrix4f matrix = new Matrix4f(modelView).translate(thing.x, thing.y + sunk, thing.z);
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
        if (chunk.glow != null) {
            LATE.add(new Late(chunk.glow, new Matrix4f(modelView)));
        }
        int x0 = at.blockX(0) - pos.getX(), z0 = at.blockZ(0) - pos.getZ();
        if (id == Headspace.PLAYGROUND && inChunk(cx, cy, Headspace.MIRROR_X, Headspace.MIRROR_Y)) {
            drawMirror(modelView, pos, id, x0 + 2 * Headspace.MIRROR_X + 1, z0 + 2 * Headspace.MIRROR_Y + 1);
        }
        // The picnics' sparkles (DW_IMPORTANTOBJ 7: three drawings, stepping 0 1 2 1), turned to the camera.
        for (int[] p : Headspace.PICNICS) {
            if (p[0] != id || !inChunk(cx, cy, p[3], p[4]) || com.omori.omorimod.headspace.BasilStage.noPicnic(id, com.omori.omorimod.headspace.BasilStage.seen())) continue;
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
        HsMap map = com.omori.omorimod.headspace.BasilStage.seen(id);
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
                piece.chunks.add(build(map, cx, cy, inside, 0, Long.MAX_VALUE));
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
        boolean[] mask = THING_MASKS.computeIfAbsent("mirror", k -> readMask(MIRROR, 384, 512));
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
        /** How lit all of it is, on top of each vertex's shade: the map's (HsMap.tint). */
        float tint = 1;
        /** Each vertex's shade (by vertex: data's size / 5). */
        float[] shades = new float[1024 / 5];

        /** Its picture is one of several, one under the other (HsMap.cliffs; 0: just the one): which, for what is added now. */
        int strip, strips;

        void add(float x, float y, float z, float u, float v) {
            if (strips > 0) {
                // (A hair in from its edges: nothing of the next one shows.)
                v = (strip + 0.002F + v * 0.996F) / strips;
            }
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
                    int grey = Math.round(Mth.clamp(shades[i / 5] * tint, 0, 1) * 255);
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
     * them, a cliff's face, a ladder, raised ground's plain grass, a rock's sides, a sheer map's faces; a map of decks,
     * open under them, has none on its ground: CONSTRUCTION IN THE LAKE's lake): where water may move under it, its ground
     * see-through there (HeadspaceWater).
     */
    static boolean ownPictureFlat(HsMap map, int tx, int ty) {
        char kind = map.kind(tx, ty);
        if (kind == 'l' || kind == 't' || map.sheer && !map.hollow) {
            return false;
        }
        return map.level(tx, ty) == 0 || kind != 'r' && kind != 'f' && kind != 'k' && map.grassX < 0;
    }

    /**
     * Coordinates relative to tile (cx, cy)'s corner, and the world's y (the map's own ground at 1); its ground's picture
     * as it is for the variant (HeadspaceGrounds: the FOGGY BRIDGE's pier without some of its walkways).
     * <p>
     * A map built as a model (HsBuilt: the CHURCH OF SOMETHING, outside and inside), or the part of one a model covers
     * (HsMap.builtAt: the mound before the OLD SHOE), is drawn as that instead of its tiles' ground: each of its quads
     * with the part its middle is over (off the map's sides, the nearest); its things (what turns to whoever looks: the
     * hill's pines, the mound's trees) as any map's.
     * <p>
     * Past {@code deadline} (System.nanoTime) with meshes of things still to make, null: they are kept, and it goes
     * on where it left off the next time.
     */
    @javax.annotation.Nullable
    private static Chunk build(HsMap map, int cx, int cy, Tiles tiles, int variant, long deadline) {
        float tw = map.width * T, th = map.height * T;
        float bx = -2 * cx, bz = -2 * cy;
        Quads ground = new Quads(), earth = new Quads(), cliff = new Quads(), dark = new Quads(), water = new Quads(), moving = new Quads();
        // (Sunk water's banks, from the things atlas.)
        Quads banks = new Quads();
        HsBuilt model = HsBuilt.of(map.key);
        Quads built = new Quads(), glow = new Quads();
        if (model != null) {
            modelQuads(built, model.quads, model, map, cx, cy, bx, bz);
            // (Its lights: as bright as drawn whatever the map's tint, see-through, drawn after everything: drawLate.)
            modelQuads(glow, model.glow, model, map, cx, cy, bx, bz);
            // (Its faces of the map's moving tiles: the fire in BASIL's stove, drawn with the moving tiles' texture, alive.)
            movingModelQuads(moving, model, map, cx, cy, bx, bz);
        }
        // A dim map (HsMap.tint: the OLD SHOE's cave): everything of it, but its lights.
        for (Quads q : new Quads[]{ground, earth, cliff, dark, water, moving, banks, built}) {
            q.tint = map.tint;
        }
        // (A look that changes on its way down: its cliffs' faces row by row, HsMap.band.)
        cliff.strips = map.cliffs;
        for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
            cliff.strip = map.band(ty);
            for (int tx = cx; tx < Math.min(map.width, cx + SIZE); tx++) {
                // (What a model covers, the whole map or part of it, is drawn as that: nothing of the tiles' there.)
                if (!tiles.own(tx, ty) || map.builtAt(tx, ty)) {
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
                float gu0 = grass ? (map.grassX(ty) * T + 0.5F) / tw : u0, gu1 = grass ? ((map.grassX(ty) + 1) * T - 0.5F) / tw : u1;
                float gv0 = grass ? (map.grassY(ty) * T + 0.5F) / th : v0, gv1 = grass ? ((map.grassY(ty) + 1) * T - 0.5F) / th : v1;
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
                    // A deck's ladder: where it is drawn, plain planks (walked to it); the ladder itself stands in its model
                    // (tools/church/Tower.java).
                    ground.flat(x, z, x + 2, z + 2, top, gu0, gv0, gu1, gv1);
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
                        float[] uv = HeadspaceWater.uv(map.key, movingKind);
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
        // under one. (Not BLACK SPACE's sequences, nor BASIL's house, seen through its floor in the end: nothing under them, black all round.)
        if (!com.omori.omorimod.blackspace.BlackSpace.isSequence(map.id) && map.id != com.omori.omorimod.headspace.BasilStage.HOUSE) {
            float wu0 = 0, wu1 = 1, wv0 = 0, wv1 = 1;
            float under = -1;
            // The map's own sides where it ends: the island's earth, else the playground's cliff.
            Quads edge = java.util.Arrays.stream(HsWorld.SKY).anyMatch(s -> s[1] == map.id) ? earth : cliff;
            for (int ty = cy; ty < Math.min(map.height, cy + SIZE); ty++) {
            cliff.strip = map.band(ty);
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
        boolean[] mask = THING_MASKS.computeIfAbsent(map.key, id -> readMask(texture(id, "_things"), map.atlasWidth, map.atlasHeight));
        List<Standing> standing = new ArrayList<>();
        int made = 0;
        for (int index = 0; index < map.things.size(); index++) {
            HsMap.Thing thing = map.things.get(index);
            // Things cut by the map's sides belong to its nearest tile.
            int tileX = Mth.clamp(Math.floorDiv(thing.left() + thing.w() / 2, T), 0, map.width - 1);
            int tileY = Mth.clamp(Math.floorDiv(thing.planeZ(), T), 0, map.height - 1);
            // (Not a tree buried under another map's raised ground: Headspace.buried.)
            if (inChunk(cx, cy, tileX, tileY)
                    && tiles.own(tileX, tileY) && !tiles.buried(index) && !map.gone(index)) {
                int pmask = thing.picket() ? picketMask(map, thing) | (crosses(map, thing) ? 16 : 0) : 0;
                // (Each of its drawings, if it moves.)
                VertexBuffer[] meshes = new VertexBuffer[thing.frameCount()];
                for (int k = 0; k < meshes.length; k++) {
                    HsMap.Thing drawing = thing.frame(k);
                    String mesh = map.key + ":" + drawing.u() + "," + drawing.v() + (drawing.picket() ? ":" + pmask : "");
                    boolean fresh = !MESHES.containsKey(mesh);
                    if (fresh && made > 0 && System.nanoTime() > deadline) {
                        return null;
                    }
                    meshes[k] = MESHES.computeIfAbsent(mesh, key -> {
                        Quads quads = new Quads();
                        quads.tint = map.tint;
                        if (drawing.picket()) {
                            addPicket(quads, mask, map, drawing, pmask);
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
                        } else if (com.omori.omorimod.headspace.PlaygroundFrames.frame(drawing)) {
                            addFrame(quads, map, drawing);
                        } else if (drawing.slatted()) {
                            addSlatBench(quads, map, drawing);
                        } else if (drawing.bench()) {
                            addBench(quads, mask, map, drawing);
                        } else if (drawing.lies()) {
                            addLying(quads, mask, map, drawing);
                        } else if (drawing.table()) {
                            addTable(quads, map, drawing);
                        } else if (drawing.ladder()) {
                            addTallLadder(quads, mask, map, drawing);
                        } else if (drawing.pierLadder()) {
                            addPierLadder(quads, map, drawing);
                        } else if (drawing.thin()) {
                            addPicture(quads, mask, new Pic(drawing.u(), drawing.v(), drawing.w(), drawing.h(), map.atlasWidth, map.atlasHeight),
                                    -drawing.w() / PX / 2, 0, 0, 1 / PX);
                        } else {
                            addThing(quads, mask, map, drawing, -drawing.w() / PX / 2, 0, 0);
                        }
                        return quads.upload();
                    });
                    if (fresh && meshes[k] != null) {
                        made++;
                    }
                    if (meshes[k] == null) {
                        meshes[k] = meshes[0];
                    }
                }
                if (meshes[0] != null) {
                    standing.add(new Standing(meshes, thing, bx + (thing.left() + thing.w() / 2F) / PX,
                            1 + 2 * map.level(tileX, tileY) + map.raised(tileX, tileY) + (thing.sky() ? SKY_HEIGHT : thing.lies() ? onTable(map, thing) : 0),
                            bz + thing.planeZ() / PX,
                            thing.fixed() && !thing.sky()));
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
        if (mv != null) parts.add(new Part(HeadspaceShaders.cutout(HeadspaceWater.movingTexture(map.key)), mv));
        VertexBuffer g = ground.upload();
        if (g != null) parts.add(new Part(HeadspaceShaders.cutout(HeadspaceGrounds.of(map, variant)), g));
        VertexBuffer bt = built.upload();
        if (bt != null) parts.add(new Part(HeadspaceShaders.cutout(texture(map.key, "_built")), bt));
        VertexBuffer e = earth.upload();
        if (e != null) parts.add(new Part(HeadspaceShaders.cutout(EARTH), e));
        VertexBuffer c = cliff.upload();
        if (c != null) parts.add(new Part(HeadspaceShaders.cutout(map.cliffs > 0 ? texture(map.key, "_cliff") : CLIFF), c));
        VertexBuffer d = dark.upload();
        if (d != null) parts.add(new Part(HeadspaceShaders.cutout(DARKNESS), d));
        VertexBuffer bk = banks.upload();
        if (bk != null) parts.add(new Part(HeadspaceShaders.cutout(texture(map.key, "_things")), bk));
        VertexBuffer gl = glow.upload();
        return new Chunk(parts, HeadspaceShaders.cutout(texture(map.key, "_things")), standing,
                gl == null ? null : new Part(HeadspaceShaders.translucent(texture(map.key, "_built")), gl));
    }

    /** The quads of a map's model that are over this part (by their middles; off the map's sides, the nearest part), as the model has them. */
    private static void modelQuads(Quads into, float[] q, HsBuilt model, HsMap map, int cx, int cy, float bx, float bz) {
        for (int i = 0; i < q.length; i += HsBuilt.QUAD) {
            float mx = (q[i] + q[i + 5] + q[i + 10] + q[i + 15]) / 4, mz = (q[i + 2] + q[i + 7] + q[i + 12] + q[i + 17]) / 4;
            if (!inChunk(cx, cy, Mth.clamp(Mth.floor(mx / 2), 0, map.width - 1), Mth.clamp(Mth.floor(mz / 2), 0, map.height - 1))) {
                continue;
            }
            into.shade = q[i + 20];
            for (int k = i; k < i + 20; k += 5) {
                into.add(bx + q[k], q[k + 1], bz + q[k + 2], q[k + 3] / model.atlasWidth, q[k + 4] / model.atlasHeight);
            }
        }
    }

    /**
     * The quads of a map's model drawn with the map's moving tiles' pictures (HsBuilt.moving: the fire in BASIL's stove)
     * that are over this part: each one's u, v are pixels of its kind's tile, put where that kind is in the moving texture.
     */
    private static void movingModelQuads(Quads into, HsBuilt model, HsMap map, int cx, int cy, float bx, float bz) {
        float[] q = model.moving;
        for (int n = 0; n < model.movingKinds.length; n++) {
            int i = n * HsBuilt.QUAD;
            float mx = (q[i] + q[i + 5] + q[i + 10] + q[i + 15]) / 4, mz = (q[i + 2] + q[i + 7] + q[i + 12] + q[i + 17]) / 4;
            if (!inChunk(cx, cy, Mth.clamp(Mth.floor(mx / 2), 0, map.width - 1), Mth.clamp(Mth.floor(mz / 2), 0, map.height - 1))) {
                continue;
            }
            float[] uv = HeadspaceWater.uv(map.key, model.movingKinds[n]);
            into.shade = q[i + 20];
            for (int k = i; k < i + 20; k += 5) {
                into.add(bx + q[k], q[k + 1], bz + q[k + 2], uv[0] + q[k + 3] / 32 * (uv[2] - uv[0]), uv[1] + q[k + 4] / 32 * (uv[3] - uv[1]));
            }
        }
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
        int[] d = DARK.get(texture(map.key, "_things"));
        if (d == null || !outline) {
            return;
        }
        float du = (d[0] + 0.5F) / map.atlasWidth, dv = (d[1] + 0.5F) / map.atlasHeight, e = 0.025F;
        float[] xs = {x0, x1}, ys = {y0, y1}, zs = {z0, z1};
        for (float y : ys) for (float z : zs) boxUv(q, du, dv, x0 - e, y - e, z - e, x1 + e, y + e, z + e);
        for (float x : xs) for (float z : zs) boxUv(q, du, dv, x - e, y0 - e, z - e, x + e, y1 + e, z + e);
        for (float x : xs) for (float y : ys) boxUv(q, du, dv, x - e, y - e, z0 - e, x + e, y + e, z1 + e);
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
     * One of the playground's frames (its hanging bars, swing set, slide: headspace/PlaygroundFrames, which also shapes
     * what players walk into there): each part's faces in its picture's colours (the light one on top, as OMORI's
     * pictures show tops; a little darker underneath and turned north), then its edges outlined in the picture's own
     * outline colour (not the forest's purple).
     */
    private static void addFrame(Quads q, HsMap map, HsMap.Thing t) {
        List<com.omori.omorimod.headspace.PlaygroundFrames.Part> parts = com.omori.omorimod.headspace.PlaygroundFrames.parts(t);
        for (var p : parts) {
            framePart(q, map, t, p);
        }
        var line = com.omori.omorimod.headspace.PlaygroundFrames.outline(t);
        for (var p : parts) {
            for (int bit = 0; bit < 12; bit++) {
                if ((p.edges() & 1 << bit) == 0) continue;
                // Bits 0..3 along a, 4..7 along b, 8..11 along c; the other two ways' 0 or 1 by the bit's own two bits.
                int along = bit / 4, first = bit & 1, second = bit >> 1 & 1;
                int i = along == 0 ? 0 : first, j = along == 0 ? first : along == 1 ? 0 : second, k = along == 2 ? 0 : second;
                var s = p.corner(i, j, k);
                var e = p.corner(along == 0 ? 1 : i, along == 1 ? 1 : j, along == 2 ? 1 : k);
                edge(q, map, t, s, e, line);
            }
        }
        q.shade = 1;
    }

    /** How thick (half) a frame's outline is: about a pixel of OMORI's across. */
    private static final float FRAME_LINE = 0.025F;

    /** A thin rod along an edge from s to e (a little past both ends), in the outline's colour. */
    private static void edge(Quads q, HsMap map, HsMap.Thing t, com.omori.omorimod.headspace.PlaygroundFrames.V s,
                             com.omori.omorimod.headspace.PlaygroundFrames.V e, com.omori.omorimod.headspace.PlaygroundFrames.Paint line) {
        var d = e.minus(s);
        var u = d.unit();
        var p = (Math.abs(u.y()) < 0.9F ? u.cross(new com.omori.omorimod.headspace.PlaygroundFrames.V(0, 1, 0))
                : u.cross(new com.omori.omorimod.headspace.PlaygroundFrames.V(1, 0, 0))).unit();
        var w = u.cross(p).unit();
        float k = FRAME_LINE;
        framePart(q, map, t, new com.omori.omorimod.headspace.PlaygroundFrames.Part(s.minus(p.times(k)).minus(w.times(k)).minus(u.times(k)),
                d.plus(u.times(2 * k)), p.times(2 * k), w.times(2 * k), line, line, line, 0, false));
    }

    /** A frame's part: its six faces, each in the colour for the way it faces. */
    private static void framePart(Quads q, HsMap map, HsMap.Thing t, com.omori.omorimod.headspace.PlaygroundFrames.Part p) {
        var middle = p.middle();
        // Each face by its corners (a, b, c along: 0 or 1), the fixed one first.
        int[][][] faces = {
                {{0, 0, 0}, {1, 0, 0}, {1, 1, 0}, {0, 1, 0}}, {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}},
                {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}}, {{0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}},
                {{0, 0, 0}, {0, 1, 0}, {0, 1, 1}, {0, 0, 1}}, {{1, 0, 0}, {1, 1, 0}, {1, 1, 1}, {1, 0, 1}}};
        for (int[][] face : faces) {
            var c0 = p.corner(face[0][0], face[0][1], face[0][2]);
            var c1 = p.corner(face[1][0], face[1][1], face[1][2]);
            var c2 = p.corner(face[2][0], face[2][1], face[2][2]);
            var c3 = p.corner(face[3][0], face[3][1], face[3][2]);
            var n = c1.minus(c0).cross(c3.minus(c0)).unit();
            var centre = c0.plus(c1).plus(c2).plus(c3).times(0.25F);
            if (n.dot(centre.minus(middle)) < 0) {
                n = n.times(-1);
            }
            var paint = n.y() > 0.5F ? p.top() : n.y() < -0.5F ? p.under() : p.side();
            q.shade = n.y() < -0.5F ? 0.82F : n.z() < -0.5F ? 0.9F : 1;
            float u = (t.u() + paint.x() + 0.5F) / map.atlasWidth, v = (t.v() + paint.y() + 0.5F) / map.atlasHeight;
            q.add(c0.x(), c0.y(), c0.z(), u, v);
            q.add(c1.x(), c1.y(), c1.z(), u, v);
            q.add(c2.x(), c2.y(), c2.z(), u, v);
            q.add(c3.x(), c3.y(), c3.z(), u, v);
        }
    }

    /**
     * A crop plot's fence (DW_VastForest's plot, 7 x 6 tiles): OMORI's own wooden fence, the drawing of segment 8's in the
     * forest's colours (the user, 2026-12-22: "cambiar los modelos que hay haciendo de vallas blancas en los cultivos de
     * basil por esas mismas vallas de madera"): its picket (9 x 20 px) and the rail to the next (7 x 8), out of the plot's
     * picture, a picket a block, along its back, its sides and either side of its gate, as thick as segment 8's.
     */
    private static void addFence(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float w = t.w() / PX, left = -w / 2, top = (14 - t.h() / 2F) / PX, bottom = (172 - t.h() / 2F) / PX;
        float lx = left + 8 / PX, rx = left + w - 8 / PX;
        // Runs: along z = top (whole width), x = lx and x = rx (top to bottom), z = bottom (the gate's sides).
        // (Corner to corner: nothing sticks out past the side posts.)
        if (t.turned()) {
            // Its gate at the top.
            float full = bottom;
            bottom = top;
            top = full;
        }
        // (Every plot's out of one picture: a plot with its back at the top, whose second picket is whole.)
        HsMap.Thing drawn = map.things.stream().filter(o -> o.fence() && !o.turned()).findFirst().orElse(t);
        Pic picket = new Pic(drawn.u() + 27, drawn.v() + 5, 9, 20, map.atlasWidth, map.atlasHeight);
        Pic rail = new Pic(drawn.u() + 36, drawn.v() + 12, 7, 8, map.atlasWidth, map.atlasHeight);
        // (A side's rails start half a picket's WIDTH from its corner, but the corner's picket, turned across it, only
        // goes half its DEPTH that way: a short length of rail from inside the picket to them, at each end.)
        Pic join = new Pic(drawn.u() + 36, drawn.v() + 12, 3, 8, map.atlasWidth, map.atlasHeight);
        float side = HsMap.GATE_SIDE;
        float[][] runs = {{lx, top, rx, top}, {lx, top, lx, bottom}, {rx, top, rx, bottom},
                {lx, bottom, lx + side, bottom}, {rx - side, bottom, rx, bottom}};
        for (float[] r : runs) {
            boolean along = r[0] == r[2];
            float x0 = Math.min(r[0], r[2]), z0 = Math.min(r[1], r[3]), len = Math.max(Math.abs(r[2] - r[0]), Math.abs(r[3] - r[1]));
            int n = Math.max(1, Math.round(len));
            for (int i = 0; i <= n; i++) {
                int from = q.size;
                // (A corner's picket once: the back's and the gate's sides have it.)
                if (!along || i > 0 && i < n) {
                    addPicture(q, mask, picket, -4.5F / PX, 0, 0);
                }
                if (i < n) {
                    addPicture(q, mask, rail, 4.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
                }
                if (along && i == 0) {
                    addPicture(q, mask, join, 1.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
                }
                if (along && i == n - 1) {
                    // (From the last rail's end on to the corner's picket.)
                    addPicture(q, mask, join, 11.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
                }
                // To its place; the sides' turned a quarter.
                for (int k = from; k < q.size; k += 5) {
                    float x = q.data[k] + i * len / n, z = q.data[k + 2];
                    q.data[k] = x0 + (along ? z : x);
                    q.data[k + 2] = z0 + (along ? x : z);
                }
            }
        }
    }

    /**
     * The station by the playground (headspace/StopParts): its back wall standing on its platform's back edge, its platform
     * laid flat, and on it, each a thing of its own, its two bollards, its timetable and its bench (cut out of its picture by
     * tools/headspace/StopCut, the platform and the wall carried on where they were drawn over them).
     */
    private static void addStop(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float platY = StopParts.PLATFORM, w = t.w() / PX, left = -w / 2;
        int aw = map.atlasWidth, ah = map.atlasHeight, backRows = StopParts.WALL_ROWS, floorRows = t.h() - backRows, pieces = StopParts.PIECES;
        float depth = floorRows / PX;
        addPicture(q, mask, new Pic(t.u(), t.v(), t.w(), backRows, aw, ah), left, StopParts.z(StopParts.WALL_ROW), platY, StopParts.WALL_DEPTH);
        // The bench: its board (two planks on top, its edge round it) on four legs.
        float bx0 = StopParts.x(StopParts.BENCH_X), bx1 = bx0 + StopParts.BENCH_W / PX;
        float bz0 = StopParts.z(StopParts.BENCH_Z), bz1 = bz0 + StopParts.BENCH_D / PX;
        float by1 = platY + StopParts.BENCH_H / PX, by0 = by1 - StopParts.BENCH_BOARD / PX, leg = 4 / PX, legD = 3 / PX;
        Pic end = new Pic(60, pieces + 10, 8, 3, aw, ah), legs = new Pic(72, pieces + 10, 4, 6, aw, ah);
        boxPic(q, bx0, by0, bz0, bx1, by1, bz1, new Pic(0, pieces + 10, 55, 3, aw, ah), end, new Pic(0, pieces, 55, 8, aw, ah), new Pic(0, pieces + 12, 55, 1, aw, ah));
        for (float lx : new float[]{bx0, bx1 - leg}) {
            for (float lz : new float[]{bz0, bz1 - legD}) {
                boxPic(q, lx, platY, lz, lx + leg, by0, lz + legD, legs, legs, null, null);
            }
        }
        // The timetable: its board (its printed face south, nothing on its back), on its post.
        float sx = StopParts.x(StopParts.SIGN_X), sy = platY + StopParts.SIGN_Y / PX, sz = StopParts.z(StopParts.POST_ROW), half = StopParts.SIGN_D / 2 / PX;
        addPicture(q, mask, new Pic(80, pieces, 20, 37, aw, ah), sx, sz + half / 2, sy, half);
        addPicture(q, mask, new Pic(104, pieces, 20, 37, aw, ah), sx, sz - half / 2, sy, half);
        float px = StopParts.x(StopParts.POST_X), pw = StopParts.POST_W / PX;
        Pic post = new Pic(128, pieces, 5, 10, aw, ah);
        boxPic(q, px, platY, sz - pw / 2, px + pw, sy, sz + pw / 2, post, post, new Pic(128, pieces, 1, 1, aw, ah), null);
        // The bollards: their bands all round, their white caps.
        float bw = StopParts.BOLLARD_W / PX, bfront = StopParts.z(StopParts.BOLLARD_ROW);
        Pic band = new Pic(136, pieces, 6, 10, aw, ah);
        for (float c : StopParts.BOLLARD_X) {
            float x = StopParts.x(c);
            boxPic(q, x, platY, bfront - bw, x + bw, platY + StopParts.BOLLARD_H / PX, bfront, band, band, new Pic(144, pieces, 6, 6, aw, ah), null);
        }
        int from = q.size;
        addPicture(q, mask, new Pic(t.u(), t.v() + backRows, t.w(), floorRows, aw, ah), left, 0, 0);
        for (int i = from; i < q.size; i += 5) {
            float y = q.data[i + 1], z = q.data[i + 2];
            q.data[i + 1] = platY + z;
            q.data[i + 2] = -y;
        }
        // Its sides down to the ground.
        box(q, map, t, t.w() / 2, t.h() - 6, left + 0.1F, 0, -depth + 0.1F, left + w - 0.1F, platY, -0.1F);
    }

    /**
     * A box from (x0, y0, z0) to (x1, y1, z1) with a picture on each face: its front's (and its back's), its sides', its
     * top's (north up), its underside's; null: none there.
     */
    private static void boxPic(Quads q, float x0, float y0, float z0, float x1, float y1, float z1, Pic front, Pic side, @Nullable Pic top, @Nullable Pic under) {
        float u0 = front.u() / (float) front.aw(), u1 = (front.u() + front.w()) / (float) front.aw();
        float v0 = front.v() / (float) front.ah(), v1 = (front.v() + front.h()) / (float) front.ah();
        q.upright(x0, z1, x1, z1, y0, y1, u0, v0, u1, v1);
        q.upright(x1, z0, x0, z0, y0, y1, u0, v0, u1, v1);
        u0 = side.u() / (float) side.aw();
        u1 = (side.u() + side.w()) / (float) side.aw();
        v0 = side.v() / (float) side.ah();
        v1 = (side.v() + side.h()) / (float) side.ah();
        q.upright(x0, z0, x0, z1, y0, y1, u0, v0, u1, v1);
        q.upright(x1, z1, x1, z0, y0, y1, u0, v0, u1, v1);
        for (Pic flat : new Pic[]{top, under}) {
            if (flat != null) {
                q.flat(x0, z0, x1, z1, flat == top ? y1 : y0, flat.u() / (float) flat.aw(), flat.v() / (float) flat.ah(),
                        (flat.u() + flat.w()) / (float) flat.aw(), (flat.v() + flat.h()) / (float) flat.ah());
            }
        }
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

    /**
     * A picket fence piece (the TRAIN STATION's), built as the fences of BASIL's crops (the user, 2026-12-25; its picket
     * and rail put by tools/headspace/PicketCut where the piece's picture is): a picket in its middle and, toward the
     * piece east and the one south of it, a rail, a picket a block on, a rail to the next piece's.
     */
    private static void addPicket(Quads q, boolean[] mask, HsMap map, HsMap.Thing t, int around) {
        Pic picket = new Pic(t.u(), t.v(), 9, 20, map.atlasWidth, map.atlasHeight);
        Pic rail = new Pic(t.u() + 9, t.v() + 7, 7, 8, map.atlasWidth, map.atlasHeight);
        Pic join = new Pic(t.u() + 9, t.v() + 7, 3, 8, map.atlasWidth, map.atlasHeight);
        boolean across = (around & (2 | 8)) != 0;
        // Its own picket: turned a quarter where the fence only goes north and south.
        int from = q.size;
        addPicture(q, mask, picket, -4.5F / PX, 0, 0);
        if (!across && around != 0) {
            turn(q, from);
        }
        for (boolean south : new boolean[]{false, true}) {
            if ((around & (south ? 4 : 2)) == 0) {
                continue;
            }
            from = q.size;
            float next = 1;
            addPicture(q, mask, rail, 4.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
            addPicture(q, mask, picket, next - 4.5F / PX, 0, 0);
            addPicture(q, mask, rail, next + 4.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
            if (south) {
                // (As at a crop plot's corners: a corner's picket, facing south, only goes half its depth this way; a short
                // length of rail from inside it to the side's rails.)
                if (across) {
                    addPicture(q, mask, join, 1.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
                }
                if ((around & 16) != 0) {
                    addPicture(q, mask, join, 2 * next - 4.5F / PX, 0, 5 / PX, THING_DEPTH - 0.5F / PX);
                }
                turn(q, from);
            }
        }
    }

    /** Whether there is a fence piece south of {@code t} going east or west too (its picket faces south). */
    private static boolean crosses(HsMap map, HsMap.Thing t) {
        int tx = (t.left() + 1) / T, ty = t.top() / T;
        return map.things.stream().filter(o -> o.picket() && (o.left() + 1) / T == tx && o.top() / T == ty + 1)
                .anyMatch(o -> (picketMask(map, o) & (2 | 8)) != 0);
    }

    /** The quads from {@code from} on, turned a quarter round their piece's middle: what went east goes south. */
    private static void turn(Quads q, int from) {
        for (int k = from; k < q.size; k += 5) {
            float x = q.data[k], z = q.data[k + 2];
            q.data[k] = z;
            q.data[k + 2] = x;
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
     * and its arm toward the south (BASIL'S HOUSE): its west arm's own board, turned to point south, a step lower on the post
     * than that one (as that one is than the east one).
     */
    private static void addSign(Quads q, boolean[] mask, HsMap map, HsMap.Thing t) {
        float left = -t.w() / PX / 2;
        addPicture(q, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), left, 0, 0);
        // (The arm's columns up to the post, its rows; how much lower each arm is than the one before.)
        int arm = 13, row = 23, high = 9, step = 7;
        float post = left + 15.5F / PX;
        int from = q.size;
        addPicture(q, mask, new Pic(t.u(), t.v() + row, arm, high, map.atlasWidth, map.atlasHeight), 0, 0, (t.h() - row - high - step) / PX);
        // Turned: what went west (its tip at 0) goes south, from the post's front.
        for (int i = from; i < q.size; i += 5) {
            float x = q.data[i], z = q.data[i + 2];
            q.data[i] = post + z;
            q.data[i + 2] = THING_DEPTH / 2 + arm / PX - x;
        }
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
     * CONSTRUCTION IN THE LAKE's bench (60 x 25), of boxes: its back's three planks (its picture's rows 0 to 2, 4 to 6 and 7
     * to 9) one over another between two posts, its seat's three planks (rows 12, 13), a pixel between them, and under it an
     * iron leg at each end, front and back (the picture's, rows 17 to 24), a bar between the two. In px from its front's
     * middle at the floor, z under 0 northward; the seat at the Vast Forest's height (9 px), sat on as it is.
     */
    private static void addSlatBench(Quads q, HsMap map, HsMap.Thing t) {
        int w = t.w(), seat = 9, deep = SLAT_DEEP;
        // The seat's planks: 3 px deep each, 2 thick, their picture's lit row on them, its shaded one round them.
        for (int i = 0; i < 3; i++) {
            int front = -i * 4, back = front - 3;
            slatBox(q, map, t, 1, back, w - 1, front, seat - 2, seat, 1, 12, 1, 14);
        }
        // Its back: planks a pixel off each other, 2 thick, between two posts that come up from the back legs.
        int[][] planks = {{19, 22, 0}, {15, 18, 4}, {11, 14, 7}};
        for (int[] p : planks) {
            slatBox(q, map, t, 1, -deep - 2, w - 1, -deep, p[0], p[1], 1, p[2], 1, p[2]);
        }
        for (int x : new int[]{8, w - 10}) {
            slatBox(q, map, t, x, -deep - 4, x + 2, -deep - 2, 0, 21, 8, 17, 8, 17);
            // The front leg, the bar to the back one, the feet.
            slatBox(q, map, t, x, -3, x + 2, -1, 1, seat - 2, 8, 17, 8, 17);
            slatBox(q, map, t, x, -deep - 2, x + 2, -3, seat - 4, seat - 2, 8, 17, 8, 17);
            slatBox(q, map, t, x - 2, -4, x + 4, 0, 0, 1, 5, 23, 5, 23);
            slatBox(q, map, t, x - 2, -deep - 5, x + 4, -deep - 1, 0, 1, 5, 23, 5, 23);
        }
        q.shade = 1;
    }

    /** How deep its seat is, its back behind it (px). */
    private static final int SLAT_DEEP = 11;

    /**
     * A box of a bench (px: x from its left, z north under 0, y up): on top and below it its picture from (fx, fy) on, a row
     * for all of it; round it from (px, py) on, as many rows as it is tall at most two (its picture's planks and legs are
     * that plain), lit from the south.
     */
    private static void slatBox(Quads q, HsMap map, HsMap.Thing t, int x0, int z0, int x1, int z1, int y0, int y1, int fx, int fy, int px, int py) {
        float left = -t.w() / PX / 2, aw = map.atlasWidth, ah = map.atlasHeight;
        float X0 = left + x0 / PX, X1 = left + x1 / PX, Z0 = z0 / PX, Z1 = z1 / PX, Y0 = y0 / PX, Y1 = y1 / PX;
        int wide = Math.min(x1 - x0, t.w() - Math.max(fx, px)), rows = Math.min(y1 - y0, t.h() - py);
        float fu0 = (t.u() + fx) / aw, fu1 = (t.u() + fx + wide) / aw, fv0 = (t.v() + fy) / ah, fv1 = (t.v() + fy + 1) / ah;
        float pu0 = (t.u() + px) / aw, pu1 = (t.u() + px + wide) / aw, pv0 = (t.v() + py) / ah, pv1 = (t.v() + py + rows) / ah;
        float eu1 = (t.u() + px + 1) / aw;
        q.shade = 1;
        q.flat(X0, Z0, X1, Z1, Y1, fu0, fv0, fu1, fv1);
        q.upright(X0, Z1, X1, Z1, Y0, Y1, pu0, pv0, pu1, pv1);
        q.shade = 0.75F;
        q.upright(X1, Z0, X0, Z0, Y0, Y1, pu0, pv0, pu1, pv1);
        q.shade = 0.85F;
        q.upright(X0, Z0, X0, Z1, Y0, Y1, pu0, pv0, eu1, pv1);
        q.upright(X1, Z1, X1, Z0, Y0, Y1, pu0, pv0, eu1, pv1);
        if (y0 > 0) {
            q.shade = 0.5F;
            q.flat(X0, Z0, X1, Z1, Y0, fu0, fv0, fu1, fv1);
        }
    }

    /**
     * A table (CAT DISSECTION's, 86 x 34), of boxes, no two faces of them on one plane (the user, 2026-12-23: "la mesa del
     * segmento 6 tiene un ligero z fighting en un lado"): its top, a slab of four pixels, its picture's rows 0 to 21 on it
     * (its last ones once more: it is tableTopRows deep) and rows 22 to 25 round it; under it, a pixel in, its rail (rows 26,
     * 27) between its four square legs (columns 1 to 4 and as many at its other end). What lies on it: things of their own.
     */
    private static void addTable(Quads q, HsMap map, HsMap.Thing t) {
        int w = t.w(), deep = t.tableTopRows(), top = Math.round(t.tableTop() * PX), under = top - TABLE_SLAB, legs = t.h() - TABLE_LEGS;
        tableFlat(q, map, t, 0, -deep, w, 22 - deep, top, 0, 0);
        tableFlat(q, map, t, 0, 22 - deep, w, 0, top, 0, 41 - deep);
        int[][] sides = {{0, 0, w, 0}, {w, -deep, 0, -deep}, {0, -deep, 0, 0}, {w, 0, w, -deep}};
        for (int[] s : sides) {
            q.shade = s[0] == s[2] ? 0.85F : s[1] == 0 ? 1 : 0.75F;
            tableSide(q, map, t, s[0], s[1], s[2], s[3], under, top, 0, 22);
        }
        q.shade = 0.5F;
        tableFlat(q, map, t, 0, -deep, w, 0, under, 0, 0);
        // Its rail, between its legs, all round.
        int in = 1, leg = 4, a = in + leg;
        q.shade = 1;
        tableSide(q, map, t, a, -in, w - a, -in, under - 2, under, a, TABLE_LEGS);
        tableSide(q, map, t, w - a, in - deep, a, in - deep, under - 2, under, a, TABLE_LEGS);
        tableSide(q, map, t, in, a - deep, in, -a, under - 2, under, a, TABLE_LEGS);
        tableSide(q, map, t, w - in, -a, w - in, a - deep, under - 2, under, a, TABLE_LEGS);
        for (int x : new int[]{in, w - a}) {
            for (int z : new int[]{in - deep, -a}) {
                int[][] around = {{x, z + leg, x + leg, z + leg}, {x + leg, z, x, z}, {x, z, x, z + leg}, {x + leg, z + leg, x + leg, z}};
                for (int[] s : around) {
                    q.shade = s[0] == s[2] ? 0.85F : s[0] < s[2] ? 1 : 0.75F;
                    tableSide(q, map, t, s[0], s[1], s[2], s[3], under - legs, under, x, TABLE_LEGS);
                }
            }
        }
        q.shade = 1;
    }

    /** How thick its top is, and its picture's first row under it (px). */
    private static final int TABLE_SLAB = 4, TABLE_LEGS = 26;

    /** A flat part of a table (px from its front's middle at the floor: x from its left, z north under 0), its picture from (px, py) on. */
    private static void tableFlat(Quads q, HsMap map, HsMap.Thing t, int x0, int z0, int x1, int z1, int y, int px, int py) {
        float left = -t.w() / PX / 2, aw = map.atlasWidth, ah = map.atlasHeight;
        q.flat(left + x0 / PX, z0 / PX, left + x1 / PX, z1 / PX, y / PX, (t.u() + px) / aw, (t.v() + py) / ah,
                (t.u() + px + x1 - x0) / aw, (t.v() + py + z1 - z0) / ah);
    }

    /** An upright part of it from (x0, z0) to (x1, z1), its picture from (px, py) on. */
    private static void tableSide(Quads q, HsMap map, HsMap.Thing t, int x0, int z0, int x1, int z1, int y0, int y1, int px, int py) {
        float left = -t.w() / PX / 2, aw = map.atlasWidth, ah = map.atlasHeight;
        int wide = Math.abs(x1 - x0) + Math.abs(z1 - z0);
        q.upright(left + x0 / PX, z0 / PX, left + x1 / PX, z1 / PX, y0 / PX, y1 / PX, (t.u() + px) / aw, (t.v() + py) / ah,
                (t.u() + px + wide) / aw, (t.v() + py + y1 - y0) / ah);
    }

    /** How high the table under what lies there is (blocks): the scalpel on CAT DISSECTION's; 0 on the ground. */
    private static float onTable(HsMap map, HsMap.Thing lying) {
        for (HsMap.Thing t : map.things) {
            float middle = lying.planeZ() - lying.h() / 2F;
            if (t.table() && lying.left() >= t.left() && lying.left() + lying.w() <= t.left() + t.w()
                    && middle < t.planeZ() && middle > t.planeZ() - t.tableTopRows()) {
                return t.tableTop();
            }
        }
        return 0;
    }

    /** A picture u, v, w, h in a texture aw x ah. */
    private record Pic(int u, int v, int w, int h, int aw, int ah) {
    }

    private static void addThing(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t, float left, float z, float y0) {
        addPicture(quads, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), left, z, y0);
    }

    /** What lies on the ground (HsMap.Thing.lies): its picture flat on it, a pixel thick, its foot to the south. */
    private static void addLying(Quads quads, boolean[] mask, HsMap map, HsMap.Thing t) {
        int from = quads.size;
        addPicture(quads, mask, new Pic(t.u(), t.v(), t.w(), t.h(), map.atlasWidth, map.atlasHeight), -t.w() / PX / 2, 0, 0, 1 / PX);
        for (int i = from; i < quads.size; i += 5) {
            float y = quads.data[i + 1], z = quads.data[i + 2];
            quads.data[i + 1] = 0.52F / PX + z;
            quads.data[i + 2] = -y;
        }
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
        addPicture(quads, mask, t, left, z, y0, THING_DEPTH);
    }

    /** A picture standing up, depth thick (its pixels' edges between its front and its back). */
    private static void addPicture(Quads quads, boolean[] mask, Pic t, float left, float z, float y0, float depth) {
        float aw = t.aw(), ah = t.ah();
        float height = t.h() / PX, front = z + depth / 2, back = z - depth / 2;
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
