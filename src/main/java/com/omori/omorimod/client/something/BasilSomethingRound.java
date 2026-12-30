package com.omori.omorimod.client.something;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.CutOutSprites;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

import static com.omori.omorimod.client.something.BasilSomethingModel.FOOT;
import static com.omori.omorimod.client.something.BasilSomethingModel.MIDDLE;
import static com.omori.omorimod.client.something.BasilSomethingModel.PIECE;

/**
 * BASIL's SOMETHING round STRANGER's hips, and nowhere else (the user, 2026-12-28: "no debe haber una version por
 * separado unicamente la de stranger"): the design of the model made of it in another chat ("puedes leer mi chat de
 * modelo de criatura para Minecraft y copiar ese diseño de something y utilizarlo", after "los dientes estan alrededor
 * da la cadera no lo hagas completamente redondo"): lumps and knots behind it, forking tendrils and pieces of OMORI's
 * drawing given thickness, its mouth opened round the body: the upper jaw behind, the lower one before, meeting in two
 * corners, the big eye's one longer out and higher. Its sticks and cubes: {@link BasilSomethingModel}.
 *
 * <p>Black, and moving little (the user, 2026-12-28: "cambiale el color a negro como habias hecho y como esta animado
 * esta bien, de hecho diria que lo animaras menos, que los ojos no parpadeasen ni la boca mordiese"): its tendrils
 * writhe and it breathes; its mouth is still and its eyes never blink.
 *
 * <p>Coming out, its tendrils push out of STRANGER's body one after another, from inside its torso, while the rest of it
 * swells from there to its own size (the user: "que salgan los tentaculos emergiendo del cuerpo de stranger y se vaya
 * haciendo mas grande la estructura de la criatura").
 *
 * <p>Laid out in the drawing's pixels from the middle of the hips: x its left (the viewer's right), y up, z before it.
 */
public final class BasilSomethingRound {

    /** How big a pixel of the drawing is on STRANGER (its model's pixels). */
    public static final float SCALE = 0.34F;
    /** Its colours: near black all over, the tips of its tendrils a little less so (to be seen on the black). */
    private static final int LIMB = 0x0B0B0E, LIMB_DARK = 0x060608, LIMB_TIP = 0x17171C;
    private static final int MASS = 0x0C0C0F, MASS_DARK = 0x050506, KNOT = 0x09090B, GUM = 0x040405, INSIDE = 0x000000;
    /** How far its mouth hangs open, always. */
    private static final float OPEN = 0.03F;
    /** Its face, OMORI's own drawing, the rim round its eyes as black as the rest (tools/something/BasilSomethingArt). */
    private static final ResourceLocation FACE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/basil_something.png");
    /** The corners of its mouth: the big eye's side (-x) and the other; how far out before and behind the middle. */
    private static final float EYE_CORNER = 42, CORNER = 37, FRONT = 13, BACK = 12;
    /** Half the mouth's height at its middle, and how much higher each corner stands. */
    private static final float GAPE = 11, EYE_UP = 9, UP = 3;
    /** How high in STRANGER's torso the rest of it swells from. */
    private static final float WITHIN = 10;
    /** The ground, under the hips (STRANGER's legs are 12 of its pixels). */
    private static final float FLOOR = -12 / SCALE;

    /** Each lump's near low left corner and far high right one, round the back and the corners; its colour. */
    private static final float[][] LUMPS = {
            {-40, -16, -34, 38, 14, -18}, {-30, -24, -30, 30, -10, -16}, {-24, 14, -36, 20, 24, -24}, {-20, -26, -24, 18, -18, -10},
            {-48, 6, -18, -36, 18, -6}, {32, -16, -20, 44, -2, -6}};
    private static final float[][] KNOTS = {
            {-56, -8, -12, -42, 14, 6}, {38, -10, -14, 52, 10, 6}, {-18, -6, -44, 14, 10, -34}, {8, 6, -40, 26, 18, -32},
            {-30, -22, 2, -18, -16, 10}, {14, -24, 0, 28, -18, 8}, {-52, 14, -10, -44, 22, -2}, {44, 6, -18, 56, 16, -8}};

    /**
     * Its tendrils: the root in the knots, a point on the way, the end, how thick at the root. Fanning out of both sides,
     * back, up behind, and down to the ground before it.
     */
    private static final float[][] WAYS = {
            {-50, 4, -4, -80, 26, -16, -130, 40, -22, 13}, {-52, 0, 4, -86, 4, 18, -134, -2, 30, 14},
            {-50, -4, -8, -80, -18, -30, -116, -30, -56, 12}, {-46, 8, -10, -66, 40, -30, -88, 66, -46, 11},
            {-46, -6, 2, -70, -28, 22, -104, -35, 44, 11},
            {46, 4, -4, 76, 24, -18, 124, 36, -26, 13}, {48, -2, 4, 84, -4, 16, 132, -8, 24, 14},
            {46, -6, -8, 74, -20, -28, 112, -34, -50, 12}, {42, 8, -12, 60, 38, -34, 80, 62, -48, 11},
            {42, -8, 2, 64, -30, 20, 98, -35, 38, 11},
            {-20, 10, -34, -34, 24, -62, -50, 30, -96, 12}, {16, 6, -36, 30, 10, -68, 46, 18, -104, 12},
            {-4, -10, -34, -2, -28, -54, 8, -35, -88, 10},
            {-12, 18, -32, -20, 44, -40, -30, 72, -38, 10}, {12, 20, -30, 24, 46, -42, 30, 80, -44, 11},
            {-36, -18, 2, -44, -32, 24, -58, -35, 50, 10}, {30, -20, 0, 38, -32, 26, 54, -35, 54, 10}};

    private final BasilSomethingModel model;
    private final PoseStack pose;
    private final float time, grown;

    private BasilSomethingRound(PoseStack pose, float time, float grown) {
        this.model = new BasilSomethingModel(pose, time);
        this.pose = pose;
        this.time = time;
        this.grown = grown;
        model.ground = FOOT - FLOOR - 2;
        model.limb = LIMB;
        model.limbDark = LIMB_DARK;
        model.limbTip = LIMB_TIP;
    }

    /**
     * Draws it {@code grown} (0 to 1, coming out) at {@code time} (ticks), the pose already at the middle of the hips, in
     * the drawing's pixels: x STRANGER's left, y up, z before it.
     */
    public static void draw(MultiBufferSource buffers, PoseStack pose, float time, float grown) {
        new BasilSomethingRound(pose, time, grown).draw(buffers);
    }

    /** ...with the floor under hips only {@code hips} of STRANGER's pixels high (down on its knees): its tendrils on it. */
    public static void draw(MultiBufferSource buffers, PoseStack pose, float time, float grown, float hips) {
        BasilSomethingRound round = new BasilSomethingRound(pose, time, grown);
        round.model.ground = FOOT + hips / SCALE - 2;
        round.draw(buffers);
    }

    private void draw(MultiBufferSource buffers) {
        pose.pushPose();
        float breath = 1 + 0.015F * (float) Math.sin(time * 0.045F);
        pose.scale(breath, breath, breath);
        // (All its cubes first, then the pieces of the drawing: taking a buffer ends the one before.)
        model.cubes = buffers.getBuffer(com.omori.omorimod.client.Cubes.type());
        tendrils();
        swelling(() -> {
            mass();
            jaws();
        });
        model.sprites = buffers.getBuffer(RenderType.entityCutoutNoCull(FACE));
        swelling(() -> {
            teeth();
            eyes();
        });
        pose.popPose();
    }

    /**
     * One of its tendrils whipping out at someone (the user, 2026-12-29: "un ataque que hara el something de basil con un
     * tentaculo"): along {@code way} (the drawing's pixels from the middle of the hips, on the world's own axes, y up),
     * {@code reach} of it out, {@code thick} at its root; its cubes into {@code buffers}.
     */
    public static void lash(MultiBufferSource buffers, PoseStack pose, float time, float[][] way, float thick, float reach) {
        BasilSomethingRound round = new BasilSomethingRound(pose, time, 1);
        float[][] points = new float[way.length][];
        for (int i = 0; i < way.length; i++) {
            points[i] = point(way[i][0], way[i][1], way[i][2]);
        }
        round.model.reach = reach;
        round.model.cubes = buffers.getBuffer(com.omori.omorimod.client.Cubes.type());
        round.model.tendril(points, thick, 5, false);
    }

    /**
     * One of its tendrils loose in the air, of its own colours (the user, 2026-12-30, of its last stand's: "que los
     * tentaculos sean de los colores del something de stranger"): along {@code way} as {@link #lash}, in {@code parts}
     * pieces (a long one that curls takes many), never under the floor {@code floor} of the drawing's pixels below the
     * hips nor over the roof {@code roof} of them above; {@code seed}: its own writhing.
     */
    public static void whip(MultiBufferSource buffers, PoseStack pose, float time, float[][] way, float thick, float reach, float floor,
                            float roof, int parts, int seed) {
        BasilSomethingRound round = new BasilSomethingRound(pose, time, 1);
        round.model.ground = FOOT + floor;
        round.model.roof = FOOT - roof;
        float[][] points = new float[way.length][];
        for (int i = 0; i < way.length; i++) {
            points[i] = point(way[i][0], way[i][1], way[i][2]);
        }
        round.model.reach = reach;
        round.model.cubes = buffers.getBuffer(com.omori.omorimod.client.Cubes.type());
        round.model.tendril(points, thick, seed, false, parts);
    }

    /** Draws {@code what} as big as the body of it is yet: small within STRANGER, swelling out to its own size. */
    private void swelling(Runnable what) {
        float size = 0.15F + 0.85F * ease((grown - 0.1F) / 0.85F);
        pose.pushPose();
        pose.translate(0, WITHIN, 0);
        pose.scale(size, size, size);
        pose.translate(0, -WITHIN, 0);
        what.run();
        pose.popPose();
    }

    private void tendrils() {
        // (Onto their knots once out of the body.)
        float onto = ease((grown - 0.4F) / 0.6F);
        for (int l = 0; l < WAYS.length; l++) {
            float[] w = WAYS[l];
            // Each at its own moment, from its own place inside the torso: bursting out fast, settling, thrashing until all out.
            float k = Math.max(0, Math.min(1, (grown - 0.45F * (l * 7 % WAYS.length) / WAYS.length) / 0.5F));
            float out = 1 - (1 - k) * (1 - k) * (1 - k);
            if (out <= 0) {
                continue;
            }
            float x = 9 * (float) Math.sin(l * 2.3F), y = 8 + 20 * (l * 0.37F % 1), z = 5 * (float) Math.cos(l * 1.7F);
            float rootX = x + (w[0] - x) * onto, rootY = y + (w[1] - y) * onto, rootZ = z + (w[2] - z) * onto;
            float size = 0.55F + 0.45F * out, thrash = (1 - k) * 24 * (float) Math.sin(time * 0.5F + l * 1.9F);

            float[][] way = {point(rootX, rootY, rootZ),
                    point(rootX + (w[3] - w[0]) * size, rootY + (w[4] - w[1]) * size + thrash, rootZ + (w[5] - w[2]) * size),
                    point(rootX + (w[6] - w[0]) * size, rootY + (w[7] - w[1]) * size - thrash, rootZ + (w[8] - w[2]) * size + thrash)};
            model.reach = out;
            model.tendril(way, w[9] * (0.6F + 0.4F * out), l * 7 + 3, true);
        }
    }

    private void mass() {
        for (int i = 0; i < LUMPS.length; i++) {
            box(LUMPS[i], i >= 2 && i < 4 ? MASS_DARK : MASS);
        }
        for (float[] k : KNOTS) {
            box(k, KNOT);
        }
    }

    // ---------------------------------------------------------------- the mouth

    private static float corner(float x) {
        return x < 0 ? EYE_CORNER : CORNER;
    }

    /** 1 at the middle of the mouth, 0 at its corners. */
    private static float middling(float x) {
        return 1 - (float) Math.pow(Math.min(1, Math.abs(x) / corner(x)), 2.2);
    }

    /** The row of a lip at {@code x}: the lower one ({@code jaw} 1) or the upper one (-1), uneven. */
    private float lip(int jaw, float x) {
        float side = Math.abs(x) / corner(x), m = middling(x);
        float y = (x < 0 ? EYE_UP : UP) * side * side - jaw * GAPE * m
                + (0.9F * (float) Math.sin(x * 0.19F + jaw * 1.7F) + 0.5F * (float) Math.sin(x * 0.41F + jaw)) * m;
        // (The lower jaw drops farthest from the corner it hinges at, not at the corners themselves.)
        return jaw > 0 ? y - OPEN * (CORNER - x) * m : y;
    }

    /** How far before the middle of the hips a lip is at {@code x}: the lower one before it, the upper one behind. */
    private float depth(int jaw, float x) {
        return (jaw > 0 ? FRONT : -BACK) * middling(x);
    }

    /** The jaws, as the creature's: a slab of the mass, the gums, and the black inside behind the teeth. */
    private void jaws() {
        int parts = 14;
        for (int jaw = -1; jaw <= 1; jaw += 2) {
            for (int i = 0; i < parts; i++) {
                float a = -EYE_CORNER + (EYE_CORNER + CORNER) * i / (float) parts, b = -EYE_CORNER + (EYE_CORNER + CORNER) * (i + 1) / (float) parts;
                float ta = 4 + 8 * middling(a), tb = 4 + 8 * middling(b);
                // The slab, its far face from the teeth; the gum at their roots; the black behind them.
                stick(at(jaw, a, 8, 0), at(jaw, b, 8, 0), ta, tb, MASS);
                stick(at(jaw, a, 1.5F, 0), at(jaw, b, 1.5F, 0), 3, 3, GUM);
                stick(at(jaw, a, -1.5F, 3), at(jaw, b, -1.5F, 3), 1 + 3 * middling(a), 1 + 3 * middling(b), INSIDE);
                if (jaw > 0 && i >= 3 && i < parts - 3) {
                    stick(at(jaw, a, 14, 1), at(jaw, b, 14, 1), 6 * middling(a), 6 * middling(b), MASS_DARK);
                }
            }
        }
    }

    /**
     * A point of a jaw at {@code x}: {@code away} from its lip the way off its teeth (down for the lower one, up for the
     * upper), {@code in} towards the body.
     */
    private Vector3f at(int jaw, float x, float away, float in) {
        float z = depth(jaw, x);
        return new Vector3f(MIDDLE + x, FOOT - (lip(jaw, x) - jaw * away), z - Math.signum(z) * in);
    }

    /**
     * Its teeth, the creature's, cut into upright slices and set round each lip: the upper ones hanging behind it, the
     * lower ones turned point up before it.
     */
    private void teeth() {
        int slice = 4;
        for (int jaw = -1; jaw <= 1; jaw += 2) {
            int v = jaw > 0 ? 64 : 32, tall = jaw > 0 ? 16 : 28;
            for (int u = 0; u < 76; u += slice) {
                int top = -1, bottom = -1;
                for (int y = 0; y < tall; y++) {
                    for (int x = 0; x < slice; x++) {
                        if (CutOutSprites.opaque(FACE, u + x, v + y)) {
                            top = top < 0 ? y : top;
                            bottom = y;
                        }
                    }
                }
                if (top < 0) {
                    continue;
                }
                float x = -EYE_CORNER + (u + slice / 2F) * (EYE_CORNER + CORNER) / 76;
                float slope = (depth(jaw, x + 1) - depth(jaw, x - 1)) / 2;
                int h = bottom - top + 1;
                pose.pushPose();
                // (Its root at the gum's edge: hanging from the upper lip, standing on the lower one.)
                float root = lip(jaw, x) + jaw * -0.5F;
                pose.translate(x, jaw > 0 ? root + h : root - h, depth(jaw, x));
                pose.mulPose(Axis.YP.rotation((float) -Math.atan(slope)));
                pose.scale(1.15F, jaw > 0 ? -1 : 1, 1);
                if (jaw > 0) {
                    // (Turned point up, its light still from above: mirrored, it came out grey.)
                    pose.last().normal().scale(1, -1, 1);
                }
                CutOutSprites.draw(model.sprites, pose, FACE, 128, 128, u, v + top, slice, h, PIECE, 0xFFFFFFFF);
                pose.popPose();
            }
        }
    }

    // ---------------------------------------------------------------- the eyes

    /** The slanted eye past its long corner, the flat one over that corner, and the big fang hanging by them. */
    private void eyes() {
        // (The atlas's 16 x 26 at (32, 0); 25 x 11 at (0, 0); 8 x 8 at (64, 0).)
        piece(32, 0, 16, 26, -EYE_CORNER - 3, EYE_UP - 15, 13, -35);
        float over = -EYE_CORNER * 0.72F;
        piece(0, 0, 25, 11, over, lip(-1, over) + 9, depth(-1, over) + 7, -30);
        float fang = -EYE_CORNER + 8;
        piece(64, 0, 8, 8, fang, lip(-1, fang) - 8, depth(-1, fang) + 7, -30);
    }

    /** A piece of the atlas, its bottom's middle at (x, y, z), turned {@code yaw} degrees. */
    private void piece(int u, int v, int w, int h, float x, float y, float z, float yaw) {
        pose.pushPose();
        pose.translate(x, y + h / 2F, z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0, -h / 2F, 0);
        CutOutSprites.draw(model.sprites, pose, FACE, 128, 128, u, v, w, h, PIECE, 0xFFFFFFFF);
        pose.popPose();
    }

    // ---------------------------------------------------------------- how it is drawn

    /** A point from the middle of the hips as the creature's drawing has it. */
    private static float[] point(float x, float y, float z) {
        return new float[]{MIDDLE + x, FOOT - y, z};
    }

    private void box(float[] c, int rgb) {
        model.box(MIDDLE + c[0], FOOT - c[4], c[2], MIDDLE + c[3], FOOT - c[1], c[5], rgb);
    }

    private void stick(Vector3f a, Vector3f b, float ta, float tb, int rgb) {
        model.stick(a, b, ta, tb, rgb);
    }

    private static float ease(float k) {
        float t = Math.max(0, Math.min(1, k));
        return t * t * (3 - 2 * t);
    }
}
