package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.item.LostDataItem;
import com.omori.omorimod.network.RiftPayload;
import com.omori.omorimod.rift.GlitchRift;
import com.omori.omorimod.rift.GlitchRifts;
import com.omori.omorimod.rift.SeaFloor;
import com.omori.omorimod.rift.SeaRift;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The GLITCH RIFTS (rift/GlitchRifts) as the client sees them. MARKED: an outline of glitches round where it will be (the
 * Vast Forest's edge curtains, standing up over the ground), glitch noises along it, flickers of what is coming; whoever
 * is near has their screen erroring and their camera shaking for those 2 seconds. OPEN: with a jolt, the piece of the
 * forest there (its map's own art, HeadspaceAnchorRenderer), glitched: jumping about, its things flickering and
 * ghosting red and cyan, its ground torn at the edges, low curtains round it, a glitch heard now and then. CLOSING:
 * glitching harder, flickering out. The sea's (rift/SeaRift): SeaRiftClient, in place of a map's piece.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RiftClient {

    private static final ResourceLocation TRACE = OmoriSprites.rl("textures/headspace/glitch_trace.png");
    private static final int FRAMES = 16;
    private static final long MARK_MS = GlitchRifts.MARK_TICKS * 50L, CLOSE_MS = GlitchRifts.CLOSE_TICKS * 50L;
    /** How near (blocks, to its middle) a player feels it come (its screen, its camera), and how far it is drawn. */
    private static final double FELT = 56, DRAWN = 192;

    /** A rift as told. */
    static final class Rift {
        final int id, map, x0, y0, w, h, originX, floorY, originZ, top;
        final long seed;
        final boolean[] mask;
        int phase = -2;
        long phaseStart;
        HeadspaceAnchorRenderer.Piece piece;
        /** One of the sea's: its floor, its things there (worked out as it is first drawn); null otherwise. */
        @Nullable
        final SeaFloor sea;
        @Nullable
        List<DeepWellDecor.Thing> things;
        /** Its edges: x0, z0, x1, z1, its ground's y there, the way out (x, z). */
        final List<float[]> edges = new ArrayList<>();

        Rift(RiftPayload p) {
            id = p.id();
            map = p.map();
            x0 = p.x0();
            y0 = p.y0();
            w = p.w();
            h = p.h();
            originX = p.originX();
            floorY = p.floorY();
            originZ = p.originZ();
            top = p.top();
            seed = p.seed();
            mask = GlitchRift.unpack(p.mask(), w * h);
            HsMap hs = Headspace.map(map);
            Level level = Minecraft.getInstance().level;
            sea = map == SeaRift.MAP ? new SeaFloor(mask, w, h, seed, floorY - (level == null ? -64 : level.getMinBuildHeight())) : null;
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int ty = y0; ty < y0 + h; ty++) {
                for (int tx = x0; tx < x0 + w; tx++) {
                    if (!owns(tx, ty)) continue;
                    float x = originX + 2 * (tx - x0), z = originZ + 2 * (ty - y0), y = sea != null ? floorY + 0.9F : floorY + 1 + 2 * hs.level(tx, ty);
                    for (int[] d : dirs) {
                        if (owns(tx + d[0], ty + d[1])) continue;
                        edges.add(d[0] != 0
                                ? new float[]{x + (d[0] > 0 ? 2 : 0), z, x + (d[0] > 0 ? 2 : 0), z + 2, y, d[0], 0}
                                : new float[]{x, z + (d[1] > 0 ? 2 : 0), x + 2, z + (d[1] > 0 ? 2 : 0), y, 0, d[1]});
                    }
                }
            }
        }

        boolean owns(int tx, int ty) {
            int i = tx - x0, j = ty - y0;
            return i >= 0 && j >= 0 && i < w && j < h && mask[j * w + i];
        }

        double centreX() {
            return originX + w;
        }

        double centreZ() {
            return originZ + h;
        }

        long elapsed() {
            return Util.getMillis() - phaseStart;
        }
    }

    private static final Map<Integer, Rift> RIFTS = new HashMap<>();

    static {
        RiftPayload.clientHandler = RiftClient::handle;
    }

    private RiftClient() {
    }

    /** (Loads the class, so its handler is set.) */
    public static void init0() {
    }

    private static void handle(RiftPayload payload) {
        if (payload.phase() == RiftPayload.GONE) {
            Rift gone = RIFTS.remove(payload.id());
            if (gone != null && gone.piece != null) {
                HeadspaceAnchorRenderer.free(gone.piece);
            }
            return;
        }
        Rift rift = RIFTS.computeIfAbsent(payload.id(), id -> new Rift(payload));
        if (rift.phase != payload.phase()) {
            rift.phase = payload.phase();
            rift.phaseStart = Util.getMillis() - payload.ticksIn() * 50L;
            // (Just now, not told late: felt.)
            if (payload.ticksIn() < 10) {
                felt(rift);
            }
        }
    }

    /** Its coming (and going) felt by whoever is near: the screen erroring, the camera shaking, the noise. */
    private static void felt(Rift rift) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.level.dimension() != Level.OVERWORLD
                || Math.hypot(mc.player.getX() - rift.centreX(), mc.player.getZ() - rift.centreZ()) > FELT) {
            return;
        }
        var sounds = mc.getSoundManager();
        switch (GlitchRift.Phase.values()[rift.phase]) {
            case MARKED -> {
                ForestStoryClient.screenErrors(MARK_MS + 300);
                CameraShake.shake(MARK_MS, 70, 1.8F, false);
                sounds.play(SimpleSoundInstance.forUI(ModSounds.MARI_STATIC.get(), 0.9F, 0.7F));
            }
            case OPEN -> {
                CameraShake.shake(800, 40, 6.5F, true);
                ForestStoryClient.screenErrors(900);
                sounds.play(SimpleSoundInstance.forUI(ModSounds.MARI_STATIC.get(), 1.1F, 1));
                sounds.play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.5F, 1));
            }
            case CLOSING -> {
                CameraShake.shake(CLOSE_MS, 50, 2.5F, true);
                ForestStoryClient.screenErrors(CLOSE_MS);
                sounds.play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 1.3F, 0.8F));
            }
        }
    }

    // ---------------------------------------------------------------- heard, specks

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || level.dimension() != Level.OVERWORLD) {
            return;
        }
        var random = level.random;
        for (Rift rift : RIFTS.values()) {
            if (rift.edges.isEmpty() || Math.hypot(mc.player.getX() - rift.centreX(), mc.player.getZ() - rift.centreZ()) > DRAWN) continue;
            boolean loud = rift.phase != GlitchRift.Phase.OPEN.ordinal();
            float[] e = rift.edges.get(random.nextInt(rift.edges.size()));
            float t = random.nextFloat();
            double x = e[0] + (e[2] - e[0]) * t, z = e[1] + (e[3] - e[1]) * t;
            double y = loud ? Math.max(e[4], rift.top) : e[4];
            if (random.nextFloat() < (loud ? 0.5F : 1 / 70F)) {
                level.playLocalSound(x, y, z, ModSounds.MARI_GLITCH.get(), SoundSource.BLOCKS, loud ? 1.2F : 0.5F, 0.5F + random.nextFloat() * 1.1F, false);
            }
            if (random.nextFloat() < (loud ? 1 / 6F : 1 / 300F)) {
                level.playLocalSound(x, y, z, ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS, loud ? 0.9F : 0.4F, 0.7F + random.nextFloat() * 0.6F, false);
            }
            for (int i = 0; i < (loud ? 6 : 1); i++) {
                if (!loud && random.nextFloat() > 0.3F) continue;
                float[] s = rift.edges.get(random.nextInt(rift.edges.size()));
                float u = random.nextFloat();
                LostDataItem.specks(level, new Vec3(s[0] + (s[2] - s[0]) * u, s[4] + random.nextFloat() * (loud ? 3 : 1.5F), s[1] + (s[3] - s[1]) * u), 0.2, 1);
            }
        }
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD || RIFTS.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        long now = Util.getMillis();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            for (Rift rift : RIFTS.values()) {
                if (Math.hypot(camera.x - rift.centreX(), camera.z - rift.centreZ()) > DRAWN) continue;
                float glitch = pieceGlitch(rift, now);
                if (glitch < 0) continue;
                if (rift.sea != null) {
                    // (Dug as it opens: nothing of it there before.)
                    if (rift.phase == GlitchRift.Phase.MARKED.ordinal()) continue;
                    if (rift.things == null) {
                        rift.things = SeaRiftClient.things(rift.sea, rift.originX, rift.floorY, rift.originZ, rift.seed);
                    }
                    if (rift.things != null) {
                        thingsDrawn = SeaRiftClient.draw(event.getPoseStack(), mc.renderBuffers().bufferSource(), camera, now, rift.things);
                        drawn++;
                    }
                    continue;
                }
                if (rift.piece == null) {
                    HeadspaceAnchorRenderer.Tiles tiles = new HeadspaceAnchorRenderer.Tiles() {
                        public boolean own(int tx, int ty) {
                            return rift.owns(tx, ty);
                        }

                        public boolean other(int tx, int ty) {
                            return false;
                        }

                        public boolean buried(int index) {
                            return Headspace.buried(rift.map, index);
                        }
                    };
                    rift.piece = HeadspaceAnchorRenderer.piece(rift.map, rift.x0, rift.y0, rift.x0 + rift.w - 1, rift.y0 + rift.h - 1, tiles);
                }
                HeadspaceAnchorRenderer.drawPiece(rift.piece, event.getPoseStack(), camera, rift.originX, rift.floorY, rift.originZ, glitch, rift.seed);
                drawn++;
            }
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(-camera.x, -camera.y, -camera.z);
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TRACE));
            Matrix4f m = pose.last().pose();
            for (Rift rift : RIFTS.values()) {
                if (Math.hypot(camera.x - rift.centreX(), camera.z - rift.centreZ()) > DRAWN) continue;
                curtains(c, pose, m, rift, now);
            }
            buffers.endBatch(RenderType.entityTranslucent(TRACE));
            for (Rift rift : RIFTS.values()) {
                if (rift.phase == GlitchRift.Phase.OPEN.ordinal() && Math.hypot(camera.x - rift.centreX(), camera.z - rift.centreZ()) < 48) {
                    tears(buffers, pose, rift, now);
                }
            }
            for (Rift rift : RIFTS.values()) {
                if (rift.sea == null || rift.phase == GlitchRift.Phase.OPEN.ordinal() || Math.hypot(camera.x - rift.centreX(), camera.z - rift.centreZ()) > DRAWN) continue;
                boolean coming = rift.phase == GlitchRift.Phase.MARKED.ordinal();
                float t = Math.min(1, rift.elapsed() / (float) (coming ? MARK_MS : CLOSE_MS));
                SeaRiftClient.flicker(buffers, pose, rift, coming ? t * 0.6F : 0.6F * (1 - t), now);
            }
            buffers.endBatch();
            pose.popPose();
        }
    }

    /** How glitched its piece is drawn now (0 to 1), or -1: not drawn (not there yet, or flickered out). */
    private static float pieceGlitch(Rift rift, long now) {
        long e = rift.elapsed();
        long seed = rift.seed + now / 60;
        if (rift.phase == GlitchRift.Phase.MARKED.ordinal()) {
            // Flickers of what is coming, more and more.
            float t = Math.min(1, e / (float) MARK_MS);
            return t > 0.45F && ForestGlitchTraces.roll(seed) < (t - 0.45F) * 0.8F ? 1 : -1;
        }
        if (rift.phase == GlitchRift.Phase.CLOSING.ordinal()) {
            float t = Math.min(1, e / (float) CLOSE_MS);
            return ForestGlitchTraces.roll(seed) < t ? -1 : 0.5F + 0.5F * t;
        }
        // Torn in hard, then settling to a steady glitching.
        return e < 1000 ? 1 - 0.55F * e / 1000F : 0.45F + 0.08F * (float) Math.sin(now / 400.0);
    }

    /** The outline: curtains of glitches standing on its edges; tall while it comes and goes, low while it is there. */
    private static void curtains(VertexConsumer c, PoseStack pose, Matrix4f m, Rift rift, long now) {
        boolean open = rift.phase == GlitchRift.Phase.OPEN.ordinal();
        float t = rift.phase == GlitchRift.Phase.MARKED.ordinal() ? Math.min(1, rift.elapsed() / (float) MARK_MS)
                : rift.phase == GlitchRift.Phase.CLOSING.ordinal() ? 1 - Math.min(1, rift.elapsed() / (float) CLOSE_MS) : 1;
        for (float[] e : rift.edges) {
            for (int layer = 0; layer < 2; layer++) {
                long seed = (long) (e[0] * 31 + e[1] * 17) + layer * 7919L + rift.id * 131L;
                long tick = now / (layer == 0 ? 70 : 110) + seed;
                // (Some frames skipped: more while it is there; while it comes, fewer and fewer.)
                if (Math.floorMod(tick * 2654435761L, open ? 3 : 9) == 0 || !open && ForestGlitchTraces.roll(tick) > 0.35F + 0.65F * t) continue;
                int frame = (int) Math.floorMod(tick, FRAMES);
                float v0 = frame / (float) FRAMES, v1 = (frame + 1) / (float) FRAMES;
                float off = 0.02F + layer * 0.35F;
                float x0 = e[0] + e[5] * off, x1 = e[2] + e[5] * off, z0 = e[1] + e[6] * off, z1 = e[3] + e[6] * off;
                float y0 = open ? e[4] - 0.02F : rift.floorY - 0.5F;
                float y1 = open ? e[4] + 2.5F * (layer == 0 ? 1 : 0.7F) : Math.max(e[4], rift.top) + 3.5F * (0.5F + 0.5F * t) * (layer == 0 ? 1 : 0.8F);
                int alpha = (int) ((layer == 0 ? 255 : 170) * (open ? 0.7F : 0.45F + 0.55F * t));
                quad(c, pose, m, x0, z0, x1, z1, y0, y1, v0, v1, alpha);
                quad(c, pose, m, x1, z1, x0, z0, y0, y1, v0, v1, alpha);
            }
        }
    }

    private static void quad(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1,
                             float v0, float v1, int alpha) {
        int color = alpha << 24 | 0xFFFFFF;
        c.addVertex(m, x0, y1, z0).setColor(color).setUv(0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x0, y0, z0).setColor(color).setUv(0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y0, z1).setColor(color).setUv(1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y1, z1).setColor(color).setUv(1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** Its ground torn by its edges: patches of it shifted aside, some red or cyan (as at the forest's own edges). */
    private static void tears(MultiBufferSource.BufferSource buffers, PoseStack pose, Rift rift, long now) {
        HsMap map = Headspace.map(rift.map);
        float tw = map.width * 32F, th = map.height * 32F;
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                "textures/headspace/" + rift.map + ".png")));
        Matrix4f m = pose.last().pose();
        for (float[] e : rift.edges) {
            long base = (long) (e[0] * 73856093) ^ (long) (e[1] * 19349663) ^ rift.seed;
            for (int k = 0; k < 3; k++) {
                long seed = base * 31 + k * 7919L + now / (60 + k * 25);
                if (ForestGlitchTraces.roll(seed) > 0.5F) continue;
                float along = ForestGlitchTraces.roll(seed + 1) * 2, into = ForestGlitchTraces.roll(seed + 2) * 1.6F;
                float w = 0.25F + ForestGlitchTraces.roll(seed + 3) * 1.3F, h = 0.12F + ForestGlitchTraces.roll(seed + 4) * 0.5F;
                float shift = (ForestGlitchTraces.roll(seed + 5) - 0.5F) * 20;
                boolean alongX = e[5] == 0;
                float x0 = alongX ? Math.min(e[0], e[2]) + along : e[0] - e[5] * into, z0 = alongX ? e[1] - e[6] * into : Math.min(e[1], e[3]) + along;
                float x1 = x0 + (alongX ? w : h), z1 = z0 + (alongX ? h : w), y = e[4] + 0.015F + k * 0.002F;
                // (Where the map's tiles are: the rift's tile (x0, y0) is at its origin.)
                float mx = (x0 - rift.originX) * 16 + rift.x0 * 32, mz = (z0 - rift.originZ) * 16 + rift.y0 * 32;
                if (rift.sea != null) {
                    // (The beach's open sea, whole tiles on from where it is: its own top's.)
                    mx = 64 + (mx + 320) % 128;
                    mz = 160 + (mz + 320) % 64;
                }
                float u0 = (mx + (alongX ? shift : 0)) / tw, u1 = u0 + (x1 - x0) * 16 / tw;
                float v0 = (mz + (alongX ? 0 : shift)) / th, v1 = v0 + (z1 - z0) * 16 / th;
                float tint = ForestGlitchTraces.roll(seed + 6);
                int color = tint < 0.2F ? 0xFFFF6A80 : tint < 0.4F ? 0xFF6AF8FF : tint < 0.5F ? 0xFF404040 : 0xFFFFFFFF;
                c.addVertex(m, x0, y, z0).setColor(color).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
                c.addVertex(m, x0, y, z1).setColor(color).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
                c.addVertex(m, x1, y, z1).setColor(color).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
                c.addVertex(m, x1, y, z0).setColor(color).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        for (Rift rift : RIFTS.values()) {
            if (rift.piece != null) HeadspaceAnchorRenderer.free(rift.piece);
        }
        RIFTS.clear();
    }

    // ---------------------------------------------------------------- tests

    /** How many times a rift's piece has been drawn; how many things of the sea's last drawn. */
    public static int drawn, thingsDrawn;

    /** The rifts the client knows: id -> phase (GlitchRift.Phase's ordinal). */
    public static Map<Integer, Integer> riftsForTests() {
        Map<Integer, Integer> out = new HashMap<>();
        RIFTS.forEach((id, r) -> out.put(id, r.phase));
        return out;
    }
}
