package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.headspace.ForestPortalBlockEntity;
import com.omori.omorimod.headspace.ForestStory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/**
 * The way out of the playground (headspace/ForestStory): a grass block, as a tesseract turning (the
 * Wikipedia's "Rotating Tesseract": turning in the plane of x and w, seen in perspective from the fourth dimension),
 * its faces the grass block's, solid; floating over the ground, glitching (jumping, stretched, torn apart, skipping,
 * red and cyan ghosts of it); torn into being all at once when it comes.
 */
public class ForestPortalRenderer implements BlockEntityRenderer<ForestPortalBlockEntity> {

    /** How long (ticks) it takes to come, glitching hard. */
    public static final int APPEAR_TICKS = 40;
    /** Its size: the 4D cube's half side (blocks, before perspective); the eye's distance in w; how fast it turns. */
    private static final float HALF = 0.5F, EYE = 3, TURN = 0.035F;
    /** Its 16 corners (each coordinate -1 or 1: bit i of the index, axis i). */
    private static final float[][] CORNERS = new float[16][4];
    /** Its 24 square faces: corners' indices round each. */
    private static final int[][] FACES = new int[24][];
    /** The two axes each face lies along. */
    private static final int[][] AXES = new int[24][];

    static {
        for (int i = 0; i < 16; i++) {
            for (int a = 0; a < 4; a++) {
                CORNERS[i][a] = (i >> a & 1) == 0 ? -1 : 1;
            }
        }
        int f = 0;
        for (int a = 0; a < 4; a++) {
            for (int b = a + 1; b < 4; b++) {
                // The two other axes, fixed at each of their 4 corners.
                int[] others = new int[2];
                int o = 0;
                for (int c = 0; c < 4; c++) if (c != a && c != b) others[o++] = c;
                for (int fixed = 0; fixed < 4; fixed++) {
                    int base = (fixed & 1) << others[0] | (fixed >> 1 & 1) << others[1];
                    AXES[f] = new int[]{a, b};
                    FACES[f++] = new int[]{base, base | 1 << a, base | 1 << a | 1 << b, base | 1 << b};
                }
            }
        }
    }

    /** Seen this frame: drawn once the world is (ForestStoryClient, AFTER_PARTICLES). */
    private static final java.util.List<ForestPortalBlockEntity> SEEN = new java.util.ArrayList<>();

    @Override
    public void render(ForestPortalBlockEntity portal, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!SEEN.contains(portal)) {
            SEEN.add(portal);
        }
    }

    /** The ones seen this frame, drawn now. */
    static void drawSeen(PoseStack pose, Vec3 camera, float partialTick) {
        if (SEEN.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (ForestPortalBlockEntity portal : SEEN) {
            BlockPos pos = portal.getBlockPos();
            pose.pushPose();
            pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            draw(portal, partialTick, pose, buffers);
            pose.popPose();
        }
        SEEN.clear();
        buffers.endBatch(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
    }

    /** Whether it is still coming (its glitches loudest), at the game's time {@code now}. */
    public static boolean coming(ForestPortalBlockEntity portal, float now) {
        return portal.appeared() >= 0 && now - portal.appeared() < APPEAR_TICKS;
    }

    /** Glitching hard a while (TV GIRL's house's cord just plugged into it): since when (Freeze ms), how long. */
    private static long surgeStart = Long.MIN_VALUE / 2, surgeMs = 1;

    /** It glitching hard for {@code ms}: at once, dying down till it holds. */
    public static void surge(long ms) {
        surgeStart = Freeze.now();
        surgeMs = Math.max(1, ms);
    }

    /** How hard it glitches from that now (0..1). */
    static float surge() {
        float t = (Freeze.now() - surgeStart) / (float) surgeMs;
        return t < 0 || t >= 1 ? 0 : t < 0.08F ? t / 0.08F : (float) Math.pow(1 - (t - 0.08F) / 0.92F, 1.4);
    }

    /** How far up (or down) its middle floats at the game's time {@code now} (blocks: what's plugged into it goes with it). */
    public static float bob(float now) {
        return Mth.sin(now * 0.05F) * 0.15F;
    }

    /** Whether TV GIRL's house's cord is plugged into it (a house near it says so), as of which game tick; whether it was held when last drawn. */
    private static boolean plugged, heldWhenDrawn;
    private static long pluggedTick = Long.MIN_VALUE;

    /** For tests: whether it was held (its cord plugged in: no glitches) when last drawn. */
    public static boolean heldForTests() {
        return heldWhenDrawn;
    }

    private static boolean plugged(ForestPortalBlockEntity portal) {
        net.minecraft.world.level.Level level = portal.getLevel();
        if (level != null && level.getGameTime() != pluggedTick) {
            pluggedTick = level.getGameTime();
            Vec3 at = ForestStory.portal();
            plugged = !level.getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, new AABB(at, at).inflate(16),
                    tv -> tv.cord() == com.omori.omorimod.headspace.TvHouseEntity.CORD_PLUGGED).isEmpty();
        }
        return plugged;
    }

    private static void draw(ForestPortalBlockEntity portal, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (portal.getLevel() == null || portal.isRemoved()) {
            return;
        }
        float now = portal.getLevel().getGameTime() + partialTick;
        BlockPos pos = portal.getBlockPos();
        Vec3 middle = ForestStory.portal();
        Random r = new Random((long) (now / 1.2F) * 0x9E3779B97F4A7C15L);
        // (A cord just plugged into it: as wild as when it came, dying down; then held, as long as it is plugged in.)
        float surge = surge();
        boolean coming = coming(portal, now) || surge > 0.35F, held = surge <= 0 && !coming(portal, now) && plugged(portal);
        heldWhenDrawn = held;
        // How hard it glitches now: coming, all the time; after, now and then (held: never).
        float hard = coming(portal, now) ? 1 : Math.max(surge, held ? 0 : r.nextInt(5) == 0 ? 0.45F : r.nextInt(3) == 0 ? 0.15F : 0);
        if (!held && r.nextFloat() < (coming ? 0.3F : 0.03F)) {
            // (Gone a moment.)
            return;
        }
        float size = coming && r.nextInt(3) == 0 ? 0.35F + 1.4F * r.nextFloat() : 1;
        float jump = hard * (coming ? 0.8F : 0.35F);
        float dx = (r.nextFloat() - 0.5F) * 2 * jump, dy = (r.nextFloat() - 0.5F) * jump, dz = (r.nextFloat() - 0.5F) * 2 * jump;
        // Stretched along one way, turned a jump ahead or back (frames skipped).
        float[] stretch = {1, 1, 1};
        if (r.nextFloat() < hard * 0.6F) {
            stretch[r.nextInt(3)] = 0.5F + 1.2F * r.nextFloat();
        }
        float skip = r.nextFloat() < hard * 0.5F ? (r.nextFloat() - 0.5F) * 2.5F : 0;
        pose.pushPose();
        pose.translate(middle.x - pos.getX() + dx, middle.y - pos.getY() + bob(now) + dy, middle.z - pos.getZ() + dz);
        pose.mulPose(Axis.YP.rotation(now * 0.008F));
        pose.mulPose(Axis.XP.rotation(0.35F));
        pose.scale(size * stretch[0], size * stretch[1], size * stretch[2]);
        Vector3f[] at = project(now * TURN + skip);
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        faces(c, pose, pose.last().pose(), at, -1, hard, r);
        // Red and cyan ghosts of it beside it.
        int ghosts = held ? 0 : coming ? 1 + r.nextInt(2) : r.nextFloat() < 0.15F + hard ? 1 : 0;
        for (int g = 0; g < ghosts; g++) {
            pose.pushPose();
            float apart = 0.12F + 0.25F * r.nextFloat() * (0.5F + hard);
            pose.translate((r.nextFloat() - 0.5F) * 2 * apart, (r.nextFloat() - 0.5F) * apart, (r.nextFloat() - 0.5F) * 2 * apart);
            faces(c, pose, pose.last().pose(), at, r.nextBoolean() ? 0xFF2B4E : 0x2BF6FF, hard, r);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Its corners turned {@code angle} in the x-w plane, seen from w = EYE: their places (blocks). */
    static Vector3f[] project(float angle) {
        float cos = Mth.cos(angle), sin = Mth.sin(angle);
        Vector3f[] out = new Vector3f[16];
        for (int i = 0; i < 16; i++) {
            float[] p = CORNERS[i];
            float x = p[0] * cos - p[3] * sin, w = p[0] * sin + p[3] * cos;
            float k = HALF * (EYE - 1) / (EYE - w);
            out[i] = new Vector3f(x * k, p[1] * k, p[2] * k);
        }
        return out;
    }

    /** The grass block's top, as the plains colour it (its sides' grass is drawn green already). */
    private static final int GRASS = 0x91BD59;

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/" + name));
    }

    /**
     * Its faces, a grass block's (lit from above and the front): those along the up axis (y, which its turn leaves be)
     * its side, grass up; those across it its top (y +1, green) or its bottom (dirt). Torn apart ({@code hard}: how
     * much); {@code tint} -1 as it is, else all of that colour (its ghosts).
     */
    private static void faces(VertexConsumer c, PoseStack pose, Matrix4f m, Vector3f[] at, int tint, float hard, Random r) {
        TextureAtlasSprite top = sprite("grass_block_top"), side = sprite("grass_block_side"), bottom = sprite("dirt");
        for (int f = 0; f < FACES.length; f++) {
            int[] face = FACES[f];
            int ax = AXES[f][0], bx = AXES[f][1];
            boolean upright = ax == 1 || bx == 1;
            boolean isTop = !upright && (face[0] >> 1 & 1) == 1;
            TextureAtlasSprite s = upright ? side : isTop ? top : bottom;
            int color = tint >= 0 ? tint : isTop ? GRASS : 0xFFFFFF;
            Vector3f a = at[face[0]], b = at[face[1]], d = at[face[3]];
            Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
            float len = n.length();
            float shade = len < 1e-5F ? 0.8F : 0.62F + 0.3F * Math.abs(n.y / len) + 0.15F * Math.abs(n.z / len);
            int red = (int) ((color >> 16 & 255) * Math.min(1, shade)), green = (int) ((color >> 8 & 255) * Math.min(1, shade)),
                    blue = (int) ((color & 255) * Math.min(1, shade));
            // Each corner's place on the picture: a side's across (its other axis) and up (y +1 at its top).
            int across = upright ? (ax == 1 ? bx : ax) : ax, down = upright ? 1 : bx;
            float[][] uv = new float[4][];
            for (int i = 0; i < 4; i++) {
                boolean u1 = (face[i] >> across & 1) == 1, v1 = upright ? (face[i] >> 1 & 1) == 0 : (face[i] >> down & 1) == 1;
                uv[i] = new float[]{u1 ? s.getU1() : s.getU0(), v1 ? s.getV1() : s.getV0()};
            }
            // Torn off: the face pushed out of its place.
            float tx = 0, ty = 0, tz = 0;
            if (hard > 0 && r.nextFloat() < hard * 0.25F) {
                float far = (0.08F + 0.3F * r.nextFloat() * hard) * HALF;
                tx = (r.nextFloat() - 0.5F) * 2 * far;
                ty = (r.nextFloat() - 0.5F) * 2 * far;
                tz = (r.nextFloat() - 0.5F) * 2 * far;
            }
            for (int i = 0; i < 4; i++) {
                Vector3f p = at[face[i]];
                c.addVertex(m, p.x + tx, p.y + ty, p.z + tz).setColor(red, green, blue, 255).setUv(uv[i][0], uv[i][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ForestPortalBlockEntity portal) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(ForestPortalBlockEntity portal) {
        return new AABB(ForestStory.portal(), ForestStory.portal()).inflate(3);
    }
}
