package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.abyss.AbbiPools;
import com.omori.omorimod.abyss.AbyssStatePayload;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * One of ABBI's pools (abyss/AbbiPools: NEIGHBOR'S ROOM's and the Vast Forest's; OMORI's "TENTACLE" events, drawn there
 * as DW_NEIGHBOURSROOM's character 6): the pool flat on the ground and her TENTACLE standing in it.
 * <ul>
 * <li>The pool: OMORI's drawing of the puddle (the empty one's three drawings, stepped through as OMORI does: 0, 1, 2,
 * 1 every 400 ms), laid flat, two blocks wide and two deep: OMORI draws it as seen from the side, a flat oval, and so it
 * looks again from where a player stands.</li>
 * <li>The TENTACLE, of blocks (the user's: what is modelled is of blocks, as Minecraft's own things; it was a flat
 * cut-out of its drawing, a sheet seen from its side): a slab a line of OMORI's drawing (21 of them, a sixteenth of a
 * block high each), as wide as the drawing is there and less deep towards its tip (tools/abyss/PoolTentacleArt:
 * textures/entity/abyss/pool_tentacle.png). Its front is the drawing itself (its suckers); its back and sides white,
 * their edges red, as the drawing's own outline; what shows of a slab's top or bottom, that red. Its faces a little
 * darker to its sides and behind (nothing else here is shaded: it is how its shape reads).</li>
 * <li>It bobs as in OMORI: its second drawing is the first one pixel lower.</li>
 * <li>Its offering given (to the player looking: each has its own, AbyssStatePayload), it sinks into its pool (OMORI's
 * four drawings of it going under, 7 frames each: here it goes down through the ground in that time) and only the
 * puddle is left; nor is it there once ABBI is gone.</li>
 * </ul>
 */
public final class PoolTentacle {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/entity/abyss/pool_tentacle.png");
    private static final float TEXTURE_W = 64, TEXTURE_H = 32;
    /** Where its picture's parts are (tools/abyss/PoolTentacleArt): its front, its back, its side (their left edges), its edge's red. */
    private static final int FRONT_U = 0, BACK_U = 16, SIDE_U = 32, EDGE_U = 48, PART_MIDDLE = 8, FRONT_MIDDLE = 7;
    /**
     * Each line of it from its tip down, in OMORI's pixels from its pool's middle: where it starts, where it ends, how
     * deep it is (as tools/abyss/PoolTentacleArt prints them).
     */
    private static final int[] FROM = {5, 4, 2, 1, -1, -2, -3, -3, -4, -5, -5, -5, -6, -6, -6, -6, -6, -6, -6, -6, -6};
    private static final int[] TO = {7, 8, 8, 8, 8, 8, 8, 7, 8, 8, 8, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6};
    private static final int[] DEPTH = {2, 2, 4, 4, 6, 6, 6, 6, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8};
    /** The puddle in its frame: the lines of it that are laid over the pool's two blocks (the frame's others are empty). */
    private static final int PUDDLE_FROM = 8, PUDDLE_TO = 24;
    /** How high over the ground the pool lies (blocks: clear of it from afar too). */
    private static final float POOL_OVER = 0.01F;
    /** OMORI's TENTACLE going under: four drawings of 7 frames. */
    public static final long SINK_MS = 4 * 7 * 1000 / 60;
    /** How bright its faces are: its front and what shows of its tops, its sides, its back, what shows of its bottoms. */
    private static final float FRONT = 1, TOP = 1, SIDE = 0.86F, BACK = 0.74F, UNDER = 0.62F;

    private PoolTentacle() {
    }

    /** How much of that pool's TENTACLE is under the ground for the player looking: 0 standing .. 1 gone. */
    public static float sunk(WhiteSpaceObjectBlockEntity entity) {
        AbbiPools.Pool pool = AbbiPools.at(entity.getLevel(), entity.getBlockPos());
        if (pool == null) {
            // (One set down by hand: just a TENTACLE.)
            return 0;
        }
        if ((AbyssStatePayload.knownPools() & pool.bit()) != 0) {
            long since = AbyssStatePayload.sinkingFor(pool.index());
            return since < 0 || since >= SINK_MS ? 1 : since / (float) SINK_MS;
        }
        return AbyssStatePayload.abbiGone() ? 1 : 0;
    }

    /**
     * Drawn from its block's floor, its middle, turned as it faces (a block a unit). {@code sheetTexture}: the puddle's
     * sheet (as drawn now), {@code frame} its drawing shown now (its top-left pixel).
     */
    static void draw(WhiteSpaceObjectBlockEntity entity, MultiBufferSource buffers, PoseStack pose, ResourceLocation sheetTexture,
                     WhiteSpaceObject.Sheet sheet, int[] frame) {
        float sunk = sunk(entity);
        pose.pushPose();
        float pixel = 1 / sheet.pixelsPerBlock;
        pose.scale(pixel, pixel, pixel);
        // The pool.
        Matrix4f m = pose.last().pose();
        VertexConsumer puddle = buffers.getBuffer(RenderType.entityCutoutNoCull(sheetTexture));
        float half = sheet.frameWidth / 2F, y = POOL_OVER * sheet.pixelsPerBlock;
        float u0 = frame[0] / (float) sheet.width, u1 = (frame[0] + sheet.frameWidth) / (float) sheet.width;
        float v0 = (frame[1] + PUDDLE_FROM) / (float) sheet.height, v1 = (frame[1] + PUDDLE_TO) / (float) sheet.height;
        vertex(puddle, pose, m, -half, y, -half, u0, v0, 1);
        vertex(puddle, pose, m, -half, y, half, u0, v1, 1);
        vertex(puddle, pose, m, half, y, half, u1, v1, 1);
        vertex(puddle, pose, m, half, y, -half, u1, v0, 1);
        if (sunk < 1) {
            // (OMORI's second drawing of it: the first, a pixel lower.)
            boolean low = frame[0] / sheet.frameWidth == 1;
            pose.translate(0, -(low ? 1 : 0) - sunk * (FROM.length + 1), 0);
            tentacle(buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), pose);
        }
        pose.popPose();
    }

    /** The TENTACLE, its foot's middle at the origin, a pixel of OMORI's a unit: its front to +z. */
    private static void tentacle(VertexConsumer consumer, PoseStack pose) {
        Matrix4f m = pose.last().pose();
        int lines = FROM.length;
        float edgeU = (EDGE_U + 1) / TEXTURE_W, edgeV = 1 / TEXTURE_H;
        for (int line = 0; line < lines; line++) {
            float x0 = FROM[line], x1 = TO[line], z = DEPTH[line] / 2F, y0 = lines - 1 - line, y1 = y0 + 1;
            float v0 = line / TEXTURE_H, v1 = (line + 1) / TEXTURE_H;
            // Its front: the drawing's own line.
            float fu0 = (FRONT_U + FRONT_MIDDLE + x0) / TEXTURE_W, fu1 = (FRONT_U + FRONT_MIDDLE + x1) / TEXTURE_W;
            vertex(consumer, pose, m, x0, y1, z, fu0, v0, FRONT);
            vertex(consumer, pose, m, x0, y0, z, fu0, v1, FRONT);
            vertex(consumer, pose, m, x1, y0, z, fu1, v1, FRONT);
            vertex(consumer, pose, m, x1, y1, z, fu1, v0, FRONT);
            // Its back.
            float bu0 = (BACK_U + FRONT_MIDDLE + x0) / TEXTURE_W, bu1 = (BACK_U + FRONT_MIDDLE + x1) / TEXTURE_W;
            vertex(consumer, pose, m, x1, y1, -z, bu1, v0, BACK);
            vertex(consumer, pose, m, x1, y0, -z, bu1, v1, BACK);
            vertex(consumer, pose, m, x0, y0, -z, bu0, v1, BACK);
            vertex(consumer, pose, m, x0, y1, -z, bu0, v0, BACK);
            // Its two sides.
            float su0 = (SIDE_U + PART_MIDDLE - z) / TEXTURE_W, su1 = (SIDE_U + PART_MIDDLE + z) / TEXTURE_W;
            vertex(consumer, pose, m, x0, y1, -z, su0, v0, SIDE);
            vertex(consumer, pose, m, x0, y0, -z, su0, v1, SIDE);
            vertex(consumer, pose, m, x0, y0, z, su1, v1, SIDE);
            vertex(consumer, pose, m, x0, y1, z, su1, v0, SIDE);
            vertex(consumer, pose, m, x1, y1, z, su1, v0, SIDE);
            vertex(consumer, pose, m, x1, y0, z, su1, v1, SIDE);
            vertex(consumer, pose, m, x1, y0, -z, su0, v1, SIDE);
            vertex(consumer, pose, m, x1, y1, -z, su0, v0, SIDE);
            // What shows of its top and of its bottom (where the lines over and under it are not): its edge's red.
            vertex(consumer, pose, m, x0, y1, -z, edgeU, edgeV, TOP);
            vertex(consumer, pose, m, x0, y1, z, edgeU, edgeV, TOP);
            vertex(consumer, pose, m, x1, y1, z, edgeU, edgeV, TOP);
            vertex(consumer, pose, m, x1, y1, -z, edgeU, edgeV, TOP);
            vertex(consumer, pose, m, x0, y0, z, edgeU, edgeV, UNDER);
            vertex(consumer, pose, m, x0, y0, -z, edgeU, edgeV, UNDER);
            vertex(consumer, pose, m, x1, y0, -z, edgeU, edgeV, UNDER);
            vertex(consumer, pose, m, x1, y0, z, edgeU, edgeV, UNDER);
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, float u, float v, float bright) {
        int c = Math.round(255 * bright);
        // (As the room's other things: lit as from above whichever way a face looks; its faces' own shade is in their colour.)
        consumer.addVertex(matrix, x, y, z).setColor(c, c, c, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}
