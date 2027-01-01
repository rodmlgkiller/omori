package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.function.IntBinaryOperator;

import static com.omori.omorimod.client.stranger.HungBody.LEFT_FOREARM;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_FOREARM;

/**
 * The two RED HANDS that pull at STRANGER's arms in the CHURCH OF SOMETHING (the user, 2026-12-31: "con 2 manos rojas tirandole
 * de los brazos"): OMORI's own drawing of BLACK SPACE's (DW_OBJECTS_WSNB, the rows that reach to a side), as thick as the
 * mod's others, each pixel a cube of it, bent: its fingers and its thumb closed round a wrist, its palm past the hand they
 * hold, its arm off to the side, waving as it is drawn and drawn straight as it pulls. Bright, and nothing round them, as
 * the others (the user: "simplemente deberian verse como si no fueran afectadas por la oscuridad").
 * <p>
 * In STRANGER's pixels about its neck ({@link HungPose}).
 */
final class HungHands {

    static final int FRAME = 32;
    /** How big one of its pixels is beside STRANGER's; how thick it is, of its own: its fingers, its palm, its arm. */
    private static final float PIXEL = 0.8F, FINGERS = 1.5F, PALM = 2.1F, ARM = 2.4F;
    /** Which of its columns, from its fingers' tips, lies over the wrist's middle; which its palm ends at. */
    private static final int OVER = 3, WRIST = 12;
    /** How far down the forearm from the elbow that is (STRANGER's pixels), and where that arm ends past it. */
    private static final float GRIP = 5, ENDS = 6 - GRIP;

    /** One picture of it, as if its fingers came first: [across from their tips][down], and what is worked out of it once. */
    static final class Drawing {
        final int[][] pixels = new int[FRAME][FRAME];
        /** How many columns there are; the row its hand's middle is; how far over that each column's middle is. */
        int columns;
        float middle;
        final float[] rides = new float[FRAME + 1];

        /** Of a frame of the sheet's (its pixels: across, down; 0xAARRGGBB), its fingers to the left or to the right. */
        Drawing(IntBinaryOperator frame, boolean leftward) {
            int first = 0;
            while (first < FRAME && !any(frame, leftward ? first : FRAME - 1 - first)) {
                first++;
            }
            for (int i = first; i < FRAME; i++) {
                for (int y = 0; y < FRAME; y++) {
                    int argb = frame.applyAsInt(leftward ? i : FRAME - 1 - i, y);
                    pixels[i - first][y] = argb >>> 24 >= 128 ? argb | 0xFF000000 : 0;
                    columns = argb >>> 24 >= 128 ? i - first + 1 : columns;
                }
            }
            float sum = 0;
            int many = 0;
            for (int i = 0; i < 9; i++) {
                for (int y = 0; y < FRAME; y++) {
                    if (pixels[i][y] != 0) {
                        sum += y + 0.5F;
                        many++;
                    }
                }
            }
            middle = sum / Math.max(1, many);
            for (int i = 0; i < columns; i++) {
                int top = -1, foot = -1;
                for (int y = 0; y < FRAME; y++) {
                    if (pixels[i][y] != 0) {
                        top = top < 0 ? y : top;
                        foot = y + 1;
                    }
                }
                rides[i] = top < 0 ? 0 : middle - (top + foot) / 2F;
            }
            rides[columns] = rides[Math.max(0, columns - 1)];
        }

        private static boolean any(IntBinaryOperator frame, int x) {
            for (int y = 0; y < FRAME; y++) {
                if (frame.applyAsInt(x, y) >>> 24 >= 128) {
                    return true;
                }
            }
            return false;
        }

        boolean there(int x, int y) {
            return x >= 0 && y >= 0 && x < FRAME && y < FRAME && pixels[x][y] != 0;
        }
    }

    /** What it holds: along that arm outward, up from it, out of the wall; where; which way its fingers slant; how hard it pulls. */
    private final Vector3f grip, along, up, front;
    private final float cos, sin, pull;
    private final Drawing drawing;
    /** Its arm's middle from its wrist on, a column at a time: where, up across it, out of its face. */
    private final Vector3f[] at, across, face;

    private HungHands(HungPose pose, int side, Drawing drawing, double t) {
        this.drawing = drawing;
        int arm = side < 0 ? RIGHT_FOREARM : LEFT_FOREARM;
        pull = side < 0 ? pose.right : pose.left;
        grip = pose.point(arm, 0, -GRIP - 0.35F * pull, 0);
        along = pose.way(arm, 0, -1, 0);
        front = pose.way(arm, 0, 0, 1);
        up = side < 0 ? new Vector3f(along).cross(front) : new Vector3f(front).cross(along);
        double slant = Math.toRadians(24 - 10 * pull);
        cos = (float) Math.cos(slant);
        sin = (float) Math.sin(slant);
        int n = Math.max(1, drawing.columns - WRIST + 1);
        at = new Vector3f[n];
        across = new Vector3f[n];
        face = new Vector3f[n];
        Vector3f[] wrist = hand(WRIST, 0);
        Vector3f out = new Vector3f(along).mul(cos).add(new Vector3f(up).mul(sin));
        double from = Math.atan2(out.y, out.x * side), wave = 1 - 0.8 * pull;
        at[0] = wrist[0];
        for (int i = 0; i < n; i++) {
            float k = i / (float) (n - 1 == 0 ? 1 : n - 1), bent = HungPose.smooth(i / 7F);
            double way = from + (Math.toRadians(9 + 6 * pull) - from) * bent + 0.42 * wave * bent * Math.sin(t * 2.0 + i * 0.36 + side);
            float cw = (float) Math.cos(way), sw = (float) Math.sin(way);
            Vector3f level = new Vector3f(side * cw, sw, 0);
            // (Turned to the front as it leaves the hand; waving a little out of it and back.)
            face[i] = new Vector3f(wrist[1]).lerp(new Vector3f(0, 0, 1), bent).normalize();
            across[i] = side < 0 ? new Vector3f(level).cross(face[i]).normalize() : new Vector3f(face[i]).cross(level).normalize();
            if (i + 1 < n) {
                float deep = -0.16F * bent + 0.22F * (float) wave * k * HungPose.sin(t * 1.5 + i * 0.3 + side * 2);
                at[i + 1] = new Vector3f(at[i]).add(level.mul(PIXEL * (1 + 0.12F * pull))).add(0, 0, deep);
            }
        }
    }

    /** One of them: {@code side} -1 at its right wrist (the viewer's left), 1 at its left. */
    static void draw(VertexConsumer out, Matrix4f to, HungPose pose, int side, Drawing drawing, double t) {
        new HungHands(pose, side, drawing, t).draw(out, to);
    }

    /**
     * A point of its hand, {@code s} columns from its fingers' tips, {@code r} of its pixels over its middle: where it is, and
     * the way it faces there. Over the arm it holds it is closed round it, square as that is, its corners off; past that
     * arm's end it is flat, going back to be in line with it.
     */
    private Vector3f[] hand(float s, float r) {
        float back = (s - OVER) * PIXEL, over = r * PIXEL;
        float a = back * cos - over * sin, u = back * sin + over * cos;
        float past = HungPose.smooth((a - ENDS + 0.4F) / 3.2F), off = 2 + FINGERS * PIXEL / 2 - 0.12F;
        // Round it: on its front; off its edge, a corner; then on back along its top, or its underside.
        float half = 1.75F, corner = 1.25F, more = Math.abs(u) - half, sign = Math.signum(u);
        float ru = u, rf = off, nu = 0, nf = 1;
        if (more > 0) {
            float turn = Math.min(1, more / (corner * (float) Math.PI / 2)), angle = turn * (float) Math.PI / 2, on = Math.max(0, more - corner * (float) Math.PI / 2);
            ru = sign * (half + corner * (float) Math.sin(angle));
            rf = off - corner * (1 - (float) Math.cos(angle)) - on;
            nu = sign * (float) Math.sin(angle);
            nf = (float) Math.cos(angle);
        }
        float flat = off + (0.5F - off) * HungPose.smooth((a - ENDS) / 5.5F);
        float pu = ru + (u - ru) * past, pf = rf + (flat - rf) * past;
        Vector3f where = new Vector3f(grip).add(along.x * a + up.x * pu + front.x * pf, along.y * a + up.y * pu + front.y * pf, along.z * a + up.z * pu + front.z * pf);
        float mu = nu * (1 - past), mf = nf + (1 - nf) * past;
        Vector3f way = new Vector3f(up).mul(mu).add(new Vector3f(front).mul(mf)).normalize();
        return new Vector3f[]{where, way};
    }

    private Vector3f[] point(int s, float r) {
        if (s <= WRIST) {
            return hand(s, r);
        }
        int i = Math.min(at.length - 1, s - WRIST);
        // (Its drawn wave, less of it the harder it pulls.)
        float ride = drawing.rides[Math.min(drawing.columns, s)] * (0.3F + 0.6F * pull) * HungPose.smooth(i / 4F);
        return new Vector3f[]{new Vector3f(at[i]).add(new Vector3f(across[i]).mul((r - ride) * PIXEL)), face[i]};
    }

    private void draw(VertexConsumer out, Matrix4f to) {
        for (int s = 0; s < drawing.columns; s++) {
            float thick = (s < 6 ? FINGERS : s < WRIST ? PALM : ARM) * PIXEL / 2;
            for (int y = 0; y < FRAME; y++) {
                if (!drawing.there(s, y)) {
                    continue;
                }
                int rgb = drawing.pixels[s][y];
                // Its corners: (this column, the next) by (its foot, its top).
                Vector3f[][] p = {point(s, drawing.middle - y - 1), point(s + 1, drawing.middle - y - 1), point(s + 1, drawing.middle - y), point(s, drawing.middle - y)};
                Vector3f[] near = new Vector3f[4], far = new Vector3f[4];
                for (int c = 0; c < 4; c++) {
                    near[c] = new Vector3f(p[c][0]).add(new Vector3f(p[c][1]).mul(thick));
                    far[c] = new Vector3f(p[c][0]).sub(new Vector3f(p[c][1]).mul(thick));
                }
                HungTendrils.quad(out, to, rgb, near[0], near[1], near[2], near[3]);
                HungTendrils.quad(out, to, rgb, far[1], far[0], far[3], far[2]);
                // (Its edges a shade off its faces, no more: it is lit all round, and yet one sees that it is solid.)
                int edge = 0xFF000000 | Math.round((rgb >> 16 & 255) * 0.9F) << 16 | Math.round((rgb >> 8 & 255) * 0.82F) << 8 | Math.round((rgb & 255) * 0.82F);
                if (!drawing.there(s, y - 1)) {
                    HungTendrils.quad(out, to, edge, near[3], near[2], far[2], far[3]);
                }
                if (!drawing.there(s, y + 1)) {
                    HungTendrils.quad(out, to, edge, far[0], far[1], near[1], near[0]);
                }
                if (!drawing.there(s - 1, y)) {
                    HungTendrils.quad(out, to, edge, far[0], near[0], near[3], far[3]);
                }
                if (!drawing.there(s + 1, y)) {
                    HungTendrils.quad(out, to, edge, near[1], far[1], far[2], near[2]);
                }
            }
        }
    }
}
