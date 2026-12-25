package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.abyss.AbbiPools;
import com.omori.omorimod.abyss.AbyssStatePayload;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * One of ABBI's pools (abyss/AbbiPools: NEIGHBOR'S ROOM's and the Vast Forest's; OMORI's "TENTACLE" events, drawn there
 * as DW_NEIGHBOURSROOM's character 6): the pool flat on the ground and her TENTACLE standing in it.
 * <ul>
 * <li>The pool: OMORI's drawing of the puddle (the empty one's three drawings, stepped through as OMORI does: 0, 1, 2,
 * 1 every 400 ms), laid flat, two blocks wide and two deep: OMORI draws it as seen from the side, a flat oval, and so it
 * looks again from where a player stands.</li>
 * <li>The TENTACLE (the user's, 2026-12-25: a cut-out with some depth again, it had been of blocks): OMORI's own drawing
 * of it (tools/abyss/PoolTentacleArt: textures/entity/abyss/pool_tentacle.png), two pixels deep as the room's other
 * things, turned to whoever looks round the pool's middle, stepping through its three drawings with the pool (the
 * middle one a pixel lower: it bobs).</li>
 * <li>Its offering given (to the player looking: each has its own, AbyssStatePayload), it goes under as in OMORI: three
 * drawings of it going down, 7 frames each, then only the puddle (the fourth); nor is it there once ABBI is gone.</li>
 * </ul>
 */
public final class PoolTentacle {

    /** Where its picture's parts are: the standing drawings from 0, those of its going under from here. */
    private static final int SINKING = 3, SINK_DRAWINGS = 3, FRAME = 32;
    /** The line of its drawings its foot is on (the waterline): the lines under it are empty. */
    private static final int FOOT_LINE = 25;
    /** The puddle in its frame: the lines of it that are laid over the pool's two blocks (the frame's others are empty). */
    private static final int PUDDLE_FROM = 8, PUDDLE_TO = 24;
    /** How high over the ground the pool lies (blocks: clear of it from afar too). */
    private static final float POOL_OVER = 0.01F;
    /** OMORI's TENTACLE going under: four drawings of 7 frames, the last the empty puddle. */
    public static final long SINK_MS = 4 * 7 * 1000 / 60;

    /** The drawing shown last (the tests): 0..5, or -1 for none. */
    private static int shown = -1;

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

    /** Which drawing of it shows: {@code step} the pool's drawing now (0..2), {@code sunk} as {@link #sunk}; -1: none. */
    public static int drawing(int step, float sunk) {
        if (sunk <= 0) {
            return step;
        }
        int under = (int) (sunk * (SINK_DRAWINGS + 1));
        return under < SINK_DRAWINGS ? SINKING + under : -1;
    }

    /** For tests: the drawing drawn last. */
    public static int shownForTests() {
        return shown;
    }

    /**
     * Drawn from its block's floor, its middle, turned as it faces (a block a unit). {@code sheetTexture}: the puddle's
     * sheet (as drawn now), {@code frame} its drawing shown now (its top-left pixel); {@code tentacle}: the TENTACLE's
     * picture (as drawn now), {@code facing}: how the block is turned (degrees, undone for the TENTACLE).
     */
    static void draw(WhiteSpaceObjectBlockEntity entity, MultiBufferSource buffers, PoseStack pose, ResourceLocation sheetTexture,
                     WhiteSpaceObject.Sheet sheet, int[] frame, ResourceLocation tentacle, float facing) {
        pose.pushPose();
        float pixel = 1 / sheet.pixelsPerBlock;
        pose.scale(pixel, pixel, pixel);
        // The pool.
        Matrix4f m = pose.last().pose();
        VertexConsumer puddle = buffers.getBuffer(RenderType.entityCutoutNoCull(sheetTexture));
        float half = sheet.frameWidth / 2F, y = POOL_OVER * sheet.pixelsPerBlock;
        float u0 = frame[0] / (float) sheet.width, u1 = (frame[0] + sheet.frameWidth) / (float) sheet.width;
        float v0 = (frame[1] + PUDDLE_FROM) / (float) sheet.height, v1 = (frame[1] + PUDDLE_TO) / (float) sheet.height;
        vertex(puddle, pose, m, -half, y, -half, u0, v0);
        vertex(puddle, pose, m, -half, y, half, u0, v1);
        vertex(puddle, pose, m, half, y, half, u1, v1);
        vertex(puddle, pose, m, half, y, -half, u1, v0);
        shown = drawing(frame[0] / sheet.frameWidth, sunk(entity));
        if (shown >= 0) {
            Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .subtract(Vec3.atBottomCenterOf(entity.getBlockPos()));
            pose.mulPose(Axis.YP.rotationDegrees(facing));
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
            // (Its foot's line on the ground: the frame's bottom that much under it.)
            pose.translate(-FRAME / 2F, -(FRAME - 1 - FOOT_LINE), 0);
            WhiteSpaceObjectRenderer.drawCutOut(buffers.getBuffer(RenderType.entityCutoutNoCull(tentacle)), pose, tentacle,
                    WhiteSpaceObject.Sheet.POOL_TENTACLE, shown * FRAME, 0, FRAME, FRAME);
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float z, float u, float v) {
        // (As the room's other things: lit as from above whichever way a face looks.)
        consumer.addVertex(matrix, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}
