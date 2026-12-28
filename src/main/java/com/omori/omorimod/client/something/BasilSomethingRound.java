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
 * <p>Black, not the creature's black-blue, and more alive (the user, 2026-12-28: "puedes hacer que el modelo ahora sea
 * mucho mas negro y animarlo si no esta"): a wave runs out along each tendril, every 2 seconds one rears up and lashes
 * the boards, the mouth chews and every 4.5 seconds gapes and bites with a shudder, the knots beat, the eyes wander.
 *
 * <p>Laid out in the drawing's pixels from the middle of the hips: x its left (the viewer's right), y up, z before it.
 */
public final class BasilSomethingRound {

    /** How big a pixel of the drawing is on STRANGER (its model's pixels). */
    public static final float SCALE = 0.34F;
    /** Its face, OMORI's own drawing, the rim round its eyes as black as the rest (tools/something/BasilSomethingArt). */
    private static final ResourceLocation FACE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/basil_something.png");

    /** Its colours: near black all over, the tips of its tendrils a little less so (to be seen on the black). */
    private static final int LIMB = 0x0B0B0E, LIMB_DARK = 0x060608, LIMB_TIP = 0x17171C;
    private static final int MASS = 0x0C0C0F, MASS_DARK = 0x050506, KNOT = 0x09090B, GUM = 0x040405, INSIDE = 0x000000;
    /** Ticks from one lash to the next, and from one bite to the next. */
    private static final float LASH_EVERY = 40, BITE_EVERY = 90;
    /** The points each tendril's way is moved by. */
    private static final int POINTS = 5;
    /** The corners of its mouth: the big eye's side (-x) and the other; how far out before and behind the middle. */
    private static final float EYE_CORNER = 42, CORNER = 37, FRONT = 13, BACK = 12;
    /** Half the mouth's height at its middle, and how much higher each corner stands. */
    private static final float GAPE = 11, EYE_UP = 9, UP = 3;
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
    private final float time, grown, open;
    /** How far into its bite the mouth is now (ticks of {@link #BITE_EVERY}). */
    private final float bite;

    private BasilSomethingRound(MultiBufferSource buffers, PoseStack pose, float time, int seed, float grown) {
        this.model = new BasilSomethingModel(pose, time, seed);

        this.pose = pose;
        this.time = time;
        this.grown = grown;
        model.ground = FOOT - FLOOR - 2;
        model.reach = ease(grown * 1.5F);
        model.limb = LIMB;
        model.limbDark = LIMB_DARK;
        model.limbTip = LIMB_TIP;
        this.bite = (time + BITE_EVERY / 2) % BITE_EVERY;
        // (Coming out, it gapes, snaps shut, then chews and bites.)
        float chew = chewing();
        this.open = grown < 0.74F ? 0.25F
                : grown < 0.84F ? 0.25F - 0.45F * ease((grown - 0.74F) / 0.1F)
                : grown < 0.94F ? -0.2F + (chew + 0.2F) * ease((grown - 0.84F) / 0.1F) : chew;
    }

    /**
     * Draws it {@code grown} (0 to 1, coming out) at {@code time} (ticks), the pose already at the middle of the hips, in
     * the drawing's pixels: x STRANGER's left, y up, z before it.
     */
    public static void draw(MultiBufferSource buffers, PoseStack pose, float time, int seed, float grown) {
        new BasilSomethingRound(buffers, pose, time, seed, grown).draw(buffers);
    }

    /** How open its mouth is now: chewing, and every bite wide, trembling, snapped shut. */
    private float chewing() {
        float chew = 0.05F + 0.11F * (float) Math.sin(time * 0.17F);
        if (bite < 14) {
            return chew + (0.3F - chew) * ease(bite / 14);
        } else if (bite < 24) {
            return 0.3F + 0.025F * (float) Math.sin(time * 1.9F);
        } else if (bite < 27) {
            return 0.3F - 0.52F * (bite - 24) / 3;
        } else if (bite < 34) {
            return -0.22F;
        }
        return -0.22F + (chew + 0.22F) * ease((bite - 34) / 10);
    }

    private void draw(MultiBufferSource buffers) {
        pose.pushPose();
        float breath = 1 + 0.028F * (float) Math.sin(time * 0.07F);
        // (The bite's snap shakes all of it.)
        if (bite >= 26 && bite < 34) {
            pose.translate(1.6F * (float) Math.sin(time * 2.7F) * (34 - bite) / 8, 0, 0);
        }
        pose.scale(breath, breath, breath);
        // (All its cubes first, then the pieces of the drawing: taking a buffer ends the one before.)
        model.cubes = buffers.getBuffer(com.omori.omorimod.client.Cubes.type());
        tendrils();
        mass();
        jaws();
        model.sprites = buffers.getBuffer(RenderType.entityCutoutNoCull(FACE));
        teeth();
        eyes();
        pose.popPose();
    }

    private void tendrils() {
        int turn = (int) (time / LASH_EVERY);
        // (Each in its turn, hopping about: 7 and their number share nothing.)
        int lashing = Math.floorMod(turn * 7 + 3, WAYS.length);
        float lash = lash(time - turn * LASH_EVERY);
        for (int l = 0; l < WAYS.length; l++) {
            float[] w = WAYS[l];
            float[][] rest = {{w[0], w[1], w[2]}, {w[3], w[4], w[5]}, {w[6], w[7], w[8]}};
            float dx = w[6] - w[0], dz = w[8] - w[2], flat = Math.max(1, (float) Math.sqrt(dx * dx + dz * dz));
            float[][] way = new float[POINTS][];
            for (int p = 0; p < POINTS; p++) {
                float u = p / (float) (POINTS - 1);
                Vector3f at = BasilSomethingModel.along(rest, u);
                // (A wave running out to the tip: up and down, and from side to side.)
                float phase = time * 0.13F - u * 4.2F + l * 2.4F;
                float swing = 14 * u * (float) Math.cos(phase * 0.8F + l);
                float y = at.y + 17 * u * (float) Math.sin(phase);
                float in = 1;
                if (l == lashing && grown >= 1) {
                    if (lash > 0) {
                        y += 52 * lash * u * u;
                        in = 1 - 0.22F * lash * u;
                    } else {
                        y += (FLOOR + 3 - y) * -lash * u * (float) Math.sqrt(u);
                        in = 1 - 0.1F * lash * u;
                    }
                }
                way[p] = point(w[0] + (at.x - w[0]) * in - dz / flat * swing, y, w[2] + (at.z - w[2]) * in + dx / flat * swing);
            }
            model.tendril(way, w[9], l * 7 + 3, true);
        }
    }

    /** A lash, {@code t} ticks into its turn: 1 reared up, -1 laid on the boards, 0 at rest. */
    private static float lash(float t) {
        if (t < 15) {
            return ease(t / 15);
        } else if (t < 19) {
            float k = (t - 15) / 4;
            return 1 - 2 * k * k;
        } else if (t < 24) {
            return -1;
        }
        return -1 + ease((t - 24) / 10);
    }

    private void mass() {
        float out = ease(Math.min(1, grown * 2));
        pose.pushPose();
        pose.scale(out, out, out);
        for (int i = 0; i < LUMPS.length; i++) {
            box(LUMPS[i], i >= 2 && i < 4 ? MASS_DARK : MASS);
        }
        for (int i = 0; i < KNOTS.length; i++) {
            // (Each knot beats, one after another.)
            float[] k = KNOTS[i], beating = new float[6];
            float swell = 1 + 0.16F * beat(time - i * 3);
            for (int axis = 0; axis < 3; axis++) {
                float middle = (k[axis] + k[axis + 3]) / 2, half = (k[axis + 3] - k[axis]) / 2 * swell;
                beating[axis] = middle - half;
                beating[axis + 3] = middle + half;
            }
            box(beating, KNOT);
        }
        pose.popPose();
    }

    /** A heart's two beats every 30 ticks, 0 to 1. */
    private static float beat(float t) {
        float in = t - 30 * (float) Math.floor(t / 30);
        return in < 6 ? (float) Math.sin(in / 6 * Math.PI) : in >= 7 && in < 13 ? 0.6F * (float) Math.sin((in - 7) / 6 * Math.PI) : 0;
    }

    // ---------------------------------------------------------------- the mouth

    /** Whether the jaws are there yet, and how much wider than at rest they still are, closing round. */
    private float sweep() {
        return ease((grown - 0.25F) / 0.45F);
    }

    private static float corner(float x) {
        return x < 0 ? EYE_CORNER : CORNER;
    }

    /** 1 at the middle of the mouth, 0 at its corners. */
    private static float middling(float x) {
        return 1 - (float) Math.pow(Math.min(1, Math.abs(x) / corner(x)), 2.2);
    }

    /** The row of a lip at {@code x}: the lower one ({@code jaw} 1) or the upper one (-1), uneven, the lower one chewing. */
    private float lip(int jaw, float x) {
        float side = Math.abs(x) / corner(x), m = middling(x);
        float y = (x < 0 ? EYE_UP : UP) * side * side - jaw * GAPE * m
                + (0.9F * (float) Math.sin(x * 0.19F + jaw * 1.7F) + 0.5F * (float) Math.sin(x * 0.41F + jaw)) * m;
        // (The lower jaw drops farthest from the corner it hinges at, not at the corners themselves; gaping, the upper
        // one lifts a little too.)
        return jaw > 0 ? y - open * (CORNER - x) * m : y + Math.max(0, open) * 20 * m;
    }

    /** How far before the middle of the hips a lip is at {@code x}: the lower one before it, the upper one behind. */
    private float depth(int jaw, float x) {
        return (jaw > 0 ? FRONT : -BACK) * middling(x) * (1 + 1.6F * (1 - sweep()));
    }

    /** The jaws, as the creature's: a slab of the mass, the gums, and the black inside behind the teeth. */
    private void jaws() {
        if (grown <= 0.25F) {
            return;
        }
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
        if (grown <= 0.25F) {
            return;
        }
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
        float come = ease((grown - 0.82F) / 0.18F);
        if (grown <= 0.25F) {
            return;
        }
        // (The atlas's 16 x 26 at (32, 0); 25 x 11 at (0, 0); 8 x 8 at (64, 0).)
        // (Wandering, twitching now and then, opened wide as it gapes.)
        float wide = 1 + 0.6F * Math.max(0, open - 0.1F);
        float wander = (float) Math.sin(time * 0.061F), twitch = (time % 47) < 3 ? 1.5F : 0, other = ((time + 19) % 31) < 3 ? -1.5F : 0;
        piece(32, 0, 16, 26, -EYE_CORNER - 3 + twitch, EYE_UP - 15, 13, -35 + 11 * wander, come * wide * model.blink(113, 40));
        float over = -EYE_CORNER * 0.72F;
        piece(0, 0, 25, 11, over + other, lip(-1, over) + 9, depth(-1, over) + 7, -30 - 9 * (float) Math.sin(time * 0.083F + 2),
                come * wide * model.blink(97, 0));

        float fang = -EYE_CORNER + 8;
        piece(64, 0, 8, 8, fang, lip(-1, fang) - 8, depth(-1, fang) + 7, -30, 1);

    }

    /** A piece of the atlas, its bottom's middle at (x, y, z), turned {@code yaw} degrees; {@code lid} of its height. */
    private void piece(int u, int v, int w, int h, float x, float y, float z, float yaw, float lid) {
        if (lid <= 0.01F) {
            return;
        }
        pose.pushPose();
        pose.translate(x, y + h / 2F, z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.scale(1, lid, 1);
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
