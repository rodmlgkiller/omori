package com.omori.omorimod.client.stairs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.BrightTypes;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.stairs.HandStairs;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/**
 * The RED HANDS that are the staircase (stairs/HandStairs), as OMORI's come on NEIGHBORS PATH: an arm a step, two from one
 * side, then two from the other; not there until someone is a few steps from them, then fading in as they glide across from
 * the side they come from (the nearer one tile, the further two, both in 64 frames), turning level, till they lie across
 * the way; from then on their fingers go on moving, one beat behind another; each gives a little under whoever stands on
 * it. Turned to no one (the user, 2026-12-31: "pero estas no miraran hacia le jugado en su lugar se empezaran a a aparecer
 * y colocar para formar una escalera"). OMORI's own drawing (as BLACK SPACE's others: DW_OBJECTS_WSNB), cut out, a light of
 * its own and nothing round it.
 */
final class StairHands {

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/whitespace/dw_objects_wsnb.png");
    private static final int SHEET_W = 384, SHEET_H = 256, FRAME = 32, COLUMN = 9, FROM_LEFT = 2, FROM_RIGHT = 1;
    /**
     * How many times as big as drawn at BLACK SPACE's scale (16 pixels a block), how thick (pixels), and how far it leans down
     * to whoever comes up (degrees): level, from under them, they were nothing but their red edges.
     */
    private static final float SCALE = 1.25F, THICK = 2, LEAN = 22;
    /** Where across its picture's rows an arm's middle is (pixels over the frame's foot); how far off the way's middle it lies, to its own side. */
    private static final float ARM_ROW = 15, ASIDE = 4;

    /** How long one takes to come (OMORI's 64 frames), and to be seen whole (36). */
    private static final float COMES = 64 / 60F, SEEN = 36 / 60F;
    /** How far it comes from (blocks): the first of two one of OMORI's tiles, the second two. */
    private static final float NEAR = 2, FAR = 4;
    /** Its pictures (0, 1, 2, 1), so long each (ms): coming (the first, the second), and lying there. */
    private static final int[] PICTURES = {0, 1, 2, 1};
    private static final int FIRST_MS = 350, SECOND_MS = 300, THERE_MS = 250;

    /** They come this many steps ahead of whoever climbs, and let go of the way this many behind; seen this many before a layer's first. */
    static final int AHEAD = 9, BEHIND = 48, KEPT = 14;
    private static final int KEPT_FADES = 6;

    /** How much of each is there (0 to 1), the beat its fingers move on, how much it gives. */
    private static final float[] HERE = new float[HandStairs.STEPS], SUNK = new float[HandStairs.STEPS];
    private static final int[] BEAT = new int[HandStairs.STEPS];

    private StairHands() {
    }

    static void clear() {
        Arrays.fill(HERE, 0);
        Arrays.fill(SUNK, 0);
    }

    /** There at once, from one to another: for whoever is found on them (come back into the game on the staircase). */
    static void there(int from, int to) {
        for (int i = Math.max(0, from); i <= Math.min(HERE.length - 1, to); i++) {
            HERE[i] = 1;
            BEAT[i] = i * 97;
        }
    }

    /** A frame of theirs: each wanted there comes or stays, each no longer wanted goes; those stood on give. */
    static void move(float seconds, java.util.function.IntPredicate wanted, java.util.function.IntPredicate stoodOn) {
        float go = seconds / COMES, give = 1 - (float) Math.exp(-seconds * 11);
        for (int i = 0; i < HERE.length; i++) {
            if (wanted.test(i)) {
                if (HERE[i] <= 0) {
                    BEAT[i] = i * 97;
                }
                HERE[i] = Math.min(1, HERE[i] + go);
            } else if (HERE[i] > 0) {
                HERE[i] = Math.max(0, HERE[i] - go);
            }
            SUNK[i] += ((stoodOn.test(i) ? 1 : 0) - SUNK[i]) * give;
        }
    }

    /** All that are seen in that layer. */
    static void draw(PoseStack view, MultiBufferSource.BufferSource buffers, Vec3 camera, int shown, long now) {
        int first = shown <= 0 ? 0 : Math.max(0, HandStairs.first(shown) - KEPT);
        int last = shown <= 0 ? HandStairs.FIRST + 2 : HERE.length;
        // (Those there; then those coming and going: where they are, then what one sees of them.)
        for (RenderType type : new RenderType[]{BrightTypes.bright(SHEET), BrightTypes.far(SHEET), BrightTypes.fading(SHEET)}) {
            boolean solid = type == BrightTypes.bright(SHEET);
            VertexConsumer consumer = buffers.getBuffer(type);
            for (int i = first; i < Math.min(last, HERE.length); i++) {
                if (HERE[i] <= 0) {
                    continue;
                }
                float seen = Math.min(1, HERE[i] * COMES / SEEN);
                if (first > 0) {
                    seen *= Mth.clamp((i - first + 1) / (float) KEPT_FADES, 0, 1);
                }
                if (seen >= 1 == solid) {
                    draw(view, consumer, camera, i, seen, now);
                }
            }
            buffers.endBatch(type);
        }
    }

    private static void draw(PoseStack view, VertexConsumer consumer, Vec3 camera, int i, float seen, long now) {
        boolean left = i / 2 % 2 == 0, second = i % 2 == 1;
        // (The climber's left, going south: east.)
        float side = left ? 1 : -1, pixel = SCALE / 16;
        float here = HERE[i], away = 1 - here;
        // Across at one pace, as OMORI's; easing only as it settles.
        float across = (second ? FAR : NEAR) * (away < 0.2F ? away * away * 2.5F + away * 0.5F : away);
        float turn = away * away;
        int beat = here < 1 ? second ? SECOND_MS : FIRST_MS : THERE_MS;
        int picture = PICTURES[(int) ((now + BEAT[i]) / beat % PICTURES.length)];
        Vec3 on = HandStairs.on(i);
        view.pushPose();
        view.translate(on.x + side * (across + ASIDE * pixel) - camera.x, on.y - 0.07F * SUNK[i] - 0.45F * turn - camera.y, on.z - camera.z);
        // Its arm's end lower as it comes, reaching up; level once there.
        view.mulPose(Axis.ZP.rotationDegrees(-side * 26 * turn));
        view.mulPose(Axis.YP.rotationDegrees(180 + side * 14 * turn));
        view.mulPose(Axis.XP.rotationDegrees(-90 + LEAN));
        view.scale(pixel, pixel, pixel);
        view.translate(0, -ARM_ROW, -THICK / 2);
        CutOutSprites.draw(consumer, view, SHEET, SHEET_W, SHEET_H, (COLUMN + picture) * FRAME, (left ? FROM_LEFT : FROM_RIGHT) * FRAME, FRAME, FRAME, THICK,
                Math.round(255 * seen) << 24 | 0xFFFFFF);
        view.popPose();
    }

    /** For tests: how many are there whole, and how many on their way. */
    static int[] countForTests() {
        int whole = 0, coming = 0;
        for (float here : HERE) {
            if (here >= 1) {
                whole++;
            } else if (here > 0) {
                coming++;
            }
        }
        return new int[]{whole, coming};
    }

    /** For tests: how much of that step's is there. */
    static float hereForTests(int step) {
        return HERE[step];
    }
}
