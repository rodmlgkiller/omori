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
    public static final int LIMB = 0x0B0B0E, LIMB_DARK = 0x060608, LIMB_TIP = 0x17171C;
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

    /** Its back, in its lumps: where what it leaves stuck in the room in STRANGER's last stand comes out of it. */
    public static final float BACK_X = 0, BACK_Y = 12, BACK_Z = -24;
    /** From how straight behind its body that hides STRANGER's head (the cosine of 30 degrees off its line from head to hips). */
    public static final float BEHIND = 0.87F;
    /**
     * In that stand, for whoever looks: how far round the middle of STRANGER's head none of its tendrils is (blocks: its
     * head and a little more), how near that any comes at all, and its head alone (for tests).
     */
    private static final float ROUND = 0.5F, NEAR = 0.42F, HEAD = 0.38F;
    /** How far aside a tendril is bowed for that at most, and by what steps it is tried (pixels). */
    private static final float MOST = 72, STEP = 4;
    /**
     * Each tendril's bow aside now (pixels: to the right of the sight or, under 0, to its left) and how far it is drawn
     * in (0 to 1); the time they were last told at (NaN: not).
     */
    private static final float[] PART = new float[WAYS.length], DRAWN_IN = new float[WAYS.length];
    private static float partedAt = Float.NaN;
    /** For tests: of its tendrils as last drawn so, how many were before that head, how many bowed aside or drawn in. */
    private static int coveringDrawn, partedDrawn;
    private static long partedDrawnAt;

    private final BasilSomethingModel model;
    private final PoseStack pose;
    private final float time, grown;
    /** What none of its tendrils is to be before for whoever looks (from the camera, as the pose is; null: nothing). */
    @javax.annotation.Nullable
    private Vector3f keep;
    private final Vector3f aside = new Vector3f(1, 0, 0);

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
        draw(buffers, pose, time, grown, hips, null);
    }

    /**
     * ...and with none of its tendrils before {@code seen} for whoever looks (where that is from the camera, as the pose
     * is; null: no matter): STRANGER's head in its last stand (the user, 2026-12-30: "que los tentaculos de something se
     * queden de manera que no tapen la cabeza de stranger para que el jugador la pueda ver en la cinematica"). One that
     * would be is bowed aside by as little as clears it; one that no bow clears is drawn in.
     */
    public static void draw(MultiBufferSource buffers, PoseStack pose, float time, float grown, float hips,
                            @javax.annotation.Nullable Vector3f seen) {
        BasilSomethingRound round = new BasilSomethingRound(pose, time, grown);
        round.model.ground = FOOT + hips / SCALE - 2;
        round.keep = seen;
        round.draw(buffers);
    }

    /**
     * It without its tendrils, its mouth round the hips as ever, at {@code time} (ticks): its cubes into {@code cubes}, the
     * pieces of the drawing into what {@code drawing} makes of its picture. Where it holds STRANGER up in the CHURCH OF
     * SOMETHING its tendrils are wound round the columns there (client/stranger/HungTendrils).
     */
    public static void body(MultiBufferSource buffers, PoseStack pose, float time, RenderType cubes, java.util.function.Function<ResourceLocation, RenderType> drawing) {
        BasilSomethingRound round = new BasilSomethingRound(pose, time, 1);
        pose.pushPose();
        float breath = round.breath();
        pose.scale(breath, breath, breath);
        round.model.cubes = buffers.getBuffer(cubes);
        round.mass();
        round.jaws();
        round.model.sprites = buffers.getBuffer(drawing.apply(FACE));
        round.teeth();
        round.eyes();
        pose.popPose();
    }

    private float breath() {
        return 1 + 0.015F * (float) Math.sin(time * 0.045F);
    }

    /** For tests: of its tendrils as last drawn in that stand, how many were before STRANGER's head, how many bowed aside or drawn in (-1: not drawn so). */
    public static int[] partedForTests() {
        return net.minecraft.Util.getMillis() - partedDrawnAt < 250 ? new int[]{coveringDrawn, partedDrawn} : new int[]{-1, -1};
    }

    private void draw(MultiBufferSource buffers) {
        pose.pushPose();
        float breath = breath();
        pose.scale(breath, breath, breath);
        if (keep != null) {
            // (Their eyes are where the pose is from. Both into its own pixels; across their sight, level.)
            org.joml.Matrix4f in = new org.joml.Matrix4f(pose.last().pose()).invert();
            float pixel = Math.max(1e-5F, pose.last().pose().transformDirection(new Vector3f(1, 0, 0)).length());
            model.eye = in.transformPosition(new Vector3f());
            model.seen = in.transformPosition(new Vector3f(keep));
            model.round = ROUND / pixel;
            model.near = NEAR / pixel;
            // (Looking along STRANGER's body from behind, that hides its head: nothing to part for.)
            Vector3f toEye = new Vector3f(model.eye).sub(model.seen);
            float along = toEye.length() * model.seen.length();
            model.keeps = along < 1e-4F || -toEye.dot(model.seen) / along < BEHIND;
            aside.set(model.seen).sub(model.eye).cross(0, 1, 0);
            if (aside.lengthSquared() < 1e-4F) {
                aside.set(1, 0, 0);
            }
            aside.normalize();
        }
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
        boolean parting = model.seen != null;
        float gone = 0;
        if (parting) {
            gone = Float.isNaN(partedAt) || time < partedAt ? 3 : Math.min(3, time - partedAt);
            partedAt = time;
            coveringDrawn = partedDrawn = 0;
            partedDrawnAt = net.minecraft.Util.getMillis();
        } else if (!Float.isNaN(partedAt)) {
            partedAt = Float.NaN;
            java.util.Arrays.fill(PART, 0);
            java.util.Arrays.fill(DRAWN_IN, 0);
        }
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
            float thick = w[9] * (0.6F + 0.4F * out);
            if (parting) {
                way = parted(l, way, thick, gone);
            }
            model.tendril(way, thick, l * 7 + 3, true);
        }
    }

    /**
     * A tendril's way with none of it before what is to be seen, for whoever looks: bowed aside by as little as clears
     * it (to the side it is on already, unless the other takes much less), getting there in a few ticks; drawn in for
     * as long as no bow of it does.
     */
    private float[][] parted(int l, float[][] way, float thick, float gone) {
        float to = 0;
        boolean in = false;
        if (model.keeps && model.clearOf(way, thick, model.round, model.near) < 0) {
            Vector3f end = new Vector3f(way[2][0] - MIDDLE, FOOT - way[2][1], way[2][2]).sub(model.eye);
            float own = PART[l] != 0 ? Math.signum(PART[l]) : end.dot(aside) < 0 ? -1 : 1, best = Float.NaN;
            for (int turn = 0; turn < 2; turn++) {
                float sign = turn == 0 ? own : -own;
                for (float far = STEP; far <= MOST; far += STEP) {
                    if (model.clearOf(bent(way, sign * far), thick, model.round, model.near) >= 0) {
                        if (Float.isNaN(best) || far < Math.abs(best) - 5 * STEP) {
                            best = sign * far;
                        }
                        break;
                    }
                }
            }
            in = Float.isNaN(best);
            to = in ? PART[l] : best;
        }
        PART[l] += (to - PART[l]) * (1 - (float) Math.pow(0.6, gone));
        if (Math.abs(to - PART[l]) < 0.4F) {
            PART[l] = to;
        }
        DRAWN_IN[l] = Math.max(0, Math.min(1, DRAWN_IN[l] + (in ? 0.14F : -0.07F) * gone));
        float[][] now = bent(way, PART[l]);
        model.reach *= 1 - ease(DRAWN_IN[l]);
        if (Math.abs(PART[l]) > 1 || DRAWN_IN[l] > 0.05F) {
            partedDrawn++;
        }
        if (model.keeps && model.reach > 0.02F && model.clearOf(now, thick, model.round * HEAD / ROUND, 0) < 0) {
            coveringDrawn++;
        }
        return now;
    }

    /** That way bowed {@code by} pixels across the sight: not at its root, all of it at its end. */
    private float[][] bent(float[][] way, float by) {
        float[][] out = new float[way.length][];
        for (int i = 0; i < way.length; i++) {
            float k = i == 0 ? 0 : i == way.length - 1 ? by : 0.6F * by;
            out[i] = new float[]{way[i][0] + aside.x * k, way[i][1] - aside.y * k, way[i][2] + aside.z * k};
        }
        return out;
    }

    /** How far inside one of its lumps or knots that point of the drawing is (pixels, from its nearest face): under 0, in none. */
    public static float within(float x, float y, float z) {
        float deepest = Float.NEGATIVE_INFINITY;
        for (float[][] boxes : new float[][][]{LUMPS, KNOTS}) {
            for (float[] b : boxes) {
                deepest = Math.max(deepest, Math.min(Math.min(Math.min(x - b[0], b[3] - x), Math.min(y - b[1], b[4] - y)), Math.min(z - b[2], b[5] - z)));
            }
        }
        return deepest;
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
