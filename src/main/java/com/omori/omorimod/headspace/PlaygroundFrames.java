package com.omori.omorimod.headspace;

import java.util.ArrayList;
import java.util.List;

/**
 * The playground's frames in 3D (HsMap.Thing bars, swing, slide), as OMORI draws them (the FOREST PLAYGROUND's
 * pictures, 92_things.png: its hanging bars, its swing set, its slide; BLACK SPACE's PLAYGROUND has them too): parts in
 * blocks from the thing's middle at its feet (x east, y up, z south: the plane it stands on), each face painted with
 * one of its picture's colours (a texel of it: the light one on what faces up, as OMORI's pictures show tops), outlined
 * as OMORI outlines things. The same parts are drawn (client/HeadspaceAnchorRenderer) and stop players
 * ({@link #boxes}: Headspace lays HeadspaceBlocks.FRAME where they are, shaped by them), so what is seen is what is
 * walked into.
 * <p>
 * Read off OMORI's pictures (its projection: a point x across, y up, z south is drawn at its picture's row
 * plane + 16 (z - y), 16 pixels a block):
 * <ul>
 * <li>The hanging bars (96 x 52): a frame two blocks up, 6 x 1.2 across, its four rails, twelve rungs between, on four
 * thin posts at its corners; light blue tops, darker blue sides.</li>
 * <li>The swing set (128 x 96): a bar nearly three blocks up with four rings where its ropes hang; at each end two legs
 * spread apart, the outer one coming forward a little, lit, the inner one going back, in shade, braced together; two
 * seats low on their ropes, each rope ending in a little V to the seat's end.</li>
 * <li>The slide (64 x 96): a pink chute with walls, from a platform near three blocks up down to the west at about 50
 * degrees, easing out along the ground at its end; two dark grooves along its bed; its ladder face on, behind the
 * platform (seen through under it), its rails up past the platform as handles.</li>
 * </ul>
 */
public final class PlaygroundFrames {

    private PlaygroundFrames() {
    }

    /** A point or a way, in blocks. */
    public record V(float x, float y, float z) {
        public V plus(V o) {
            return new V(x + o.x, y + o.y, z + o.z);
        }

        public V minus(V o) {
            return new V(x - o.x, y - o.y, z - o.z);
        }

        public V times(float k) {
            return new V(x * k, y * k, z * k);
        }

        public float dot(V o) {
            return x * o.x + y * o.y + z * o.z;
        }

        public V cross(V o) {
            return new V(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
        }

        public float length() {
            return (float) Math.sqrt(x * x + y * y + z * z);
        }

        public V unit() {
            float l = length();
            return l < 1e-6F ? this : times(1 / l);
        }

        public V lerp(V o, float t) {
            return new V(x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t);
        }
    }

    /** A colour of the thing's picture: its texel (x, y), in the picture. */
    public record Paint(int x, int y) {
    }

    /**
     * Its edges: those along {@code a} (bits 0..3: at b 0 or 1, c 0 or 1: b + 2c), along {@code b} (bits 4..7: a + 2c),
     * along {@code c} (bits 8..11: a + 2b).
     */
    public static final int ALL = 0xFFF, NONE = 0, ALONG_A = 0xF, ALONG_B = 0xF0, ALONG_C = 0xF00;

    /**
     * A part: the solid from its corner {@code o} along {@code a}, {@code b}, {@code c} (a box when they go along the axes,
     * else leaning or sloping), its faces painted {@code top} (facing up), {@code side}, {@code under} (facing down); the
     * edges outlined ({@link #ALL}...); whether players walk into it, and whether they walk up and down it (a ramp: the
     * slide's chute).
     */
    public record Part(V o, V a, V b, V c, Paint top, Paint side, Paint under, int edges, boolean solid, boolean ramp) {

        public Part(V o, V a, V b, V c, Paint top, Paint side, Paint under, int edges, boolean solid) {
            this(o, a, b, c, top, side, under, edges, solid, false);
        }

        /** Its corner a i, b j, c k along (0 or 1 each). */
        public V corner(int i, int j, int k) {
            return o.plus(a.times(i)).plus(b.times(j)).plus(c.times(k));
        }

        public V middle() {
            return o.plus(a.times(0.5F)).plus(b.times(0.5F)).plus(c.times(0.5F));
        }

        /**
         * Boxes round it (min x, y, z, max x, y, z), for walking into: one round all of it (a leaning leg stays a straight
         * post to walk into: in slices, each a little further back as it goes up, it would be climbed like stairs); a ramp
         * in slices along what slopes, each slice's box at most a sixteenth of a block bigger than the slice (walked up and
         * down in little steps).
         */
        public void boxes(List<float[]> out) {
            int na = ramp ? slices(a) : 1, nb = ramp ? slices(b) : 1, nc = ramp ? slices(c) : 1;
            for (int i = 0; i < na; i++) {
                for (int j = 0; j < nb; j++) {
                    for (int k = 0; k < nc; k++) {
                        V o2 = o.plus(a.times((float) i / na)).plus(b.times((float) j / nb)).plus(c.times((float) k / nc));
                        V a2 = a.times(1F / na), b2 = b.times(1F / nb), c2 = c.times(1F / nc);
                        float[] box = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
                        for (int n = 0; n < 8; n++) {
                            V p = o2.plus(a2.times(n & 1)).plus(b2.times(n >> 1 & 1)).plus(c2.times(n >> 2 & 1));
                            box[0] = Math.min(box[0], p.x);
                            box[1] = Math.min(box[1], p.y);
                            box[2] = Math.min(box[2], p.z);
                            box[3] = Math.max(box[3], p.x);
                            box[4] = Math.max(box[4], p.y);
                            box[5] = Math.max(box[5], p.z);
                        }
                        out.add(box);
                    }
                }
            }
        }

        /** How many slices along that way keep the boxes close: its two smaller parts, a sixteenth each slice. */
        private static int slices(V v) {
            float ax = Math.abs(v.x), ay = Math.abs(v.y), az = Math.abs(v.z);
            float off = ax + ay + az - Math.max(ax, Math.max(ay, az));
            return Math.max(1, (int) Math.ceil(off / (1 / 16F) - 1e-4));
        }
    }

    /** Which picture of the thing it is: the FOREST PLAYGROUND's (0) or BLACK SPACE's (1: the swing set its own drawing). */
    private static int variant(HsMap.Thing t) {
        return t.swing() ? (t.w() == 128 ? 0 : 1) : t.slide() ? (t.h() == 96 ? 0 : 1) : 0;
    }

    /** Where in each picture of it a texel of the FOREST PLAYGROUND's is (BLACK SPACE's slide: the same, cut 19 rows less). */
    private static Paint at(HsMap.Thing t, int x, int y) {
        return t.slide() && variant(t) == 1 ? new Paint(x, y - 19) : new Paint(x, y);
    }

    /** The colour its outlines have (OMORI's: dark blue for the FOREST PLAYGROUND's; BLACK SPACE's swing set, purple). */
    public static Paint outline(HsMap.Thing t) {
        if (t.bars()) return new Paint(0, 1);
        if (t.swing()) return variant(t) == 0 ? new Paint(21, 44) : new Paint(5, 1);
        return at(t, 44, 19);
    }

    /** Its parts (none if it isn't one of the playground's frames). */
    public static List<Part> parts(HsMap.Thing t) {
        List<Part> out = new ArrayList<>();
        if (t.bars()) {
            bars(out);
        } else if (t.swing()) {
            swing(out, variant(t));
        } else if (t.slide()) {
            slide(out, t);
        }
        return out;
    }

    /** Whether it is one of the playground's frames. */
    public static boolean frame(HsMap.Thing t) {
        return t.bars() || t.swing() || t.slide();
    }

    private static Part box(float x0, float y0, float z0, float x1, float y1, float z1, Paint top, Paint side, Paint under, int edges, boolean solid) {
        return new Part(new V(x0, y0, z0), new V(x1 - x0, 0, 0), new V(0, y1 - y0, 0), new V(0, 0, z1 - z0), top, side, under, edges, solid);
    }

    /**
     * A rod from p to q, {@code r} either side of its middle: standing (more up than across: its ends level, a square
     * across) or lying (its sides upright, its ends upright).
     */
    private static Part rod(V p, V q, float r, Paint top, Paint side, Paint under, int edges, boolean solid) {
        V d = q.minus(p);
        if (Math.abs(d.y) > Math.max(Math.abs(d.x), Math.abs(d.z))) {
            return new Part(p.minus(new V(r, 0, r)), new V(2 * r, 0, 0), new V(0, 0, 2 * r), d, top, side, under, edges, solid);
        }
        V across = d.cross(new V(0, 1, 0)).unit().times(2 * r);
        return new Part(p.minus(new V(0, r, 0)).minus(across.times(0.5F)), d, new V(0, 2 * r, 0), across, top, side, under, edges, solid);
    }

    // ---------------------------------------------------------------- the hanging bars

    /** Its frame's half length, its front and back (z), its top, its rails' thickness (blocks). */
    public static final float BARS_HALF = 2.94F, BARS_FRONT = 0.28F, BARS_BACK = -0.94F, BARS_TOP = 2.0F, BARS_RAIL = 0.125F;

    private static void bars(List<Part> out) {
        Paint top = new Paint(1, 1), side = new Paint(3, 2), rungTop = new Paint(9, 4), rungSide = new Paint(9, 17), post = new Paint(1, 22);
        float x = BARS_HALF, f = BARS_FRONT, b = BARS_BACK, t = BARS_TOP, r = BARS_RAIL;
        // Its rails all round: front, back, and its ends.
        out.add(box(-x, t - r, f - r, x, t, f, top, side, side, ALL, true));
        out.add(box(-x, t - r, b, x, t, b + r, top, side, side, ALL, true));
        out.add(box(-x, t - r, b + r, -x + r, t, f - r, top, side, side, ALL, true));
        out.add(box(x - r, t - r, b + r, x, t, f - r, top, side, side, ALL, true));
        // Twelve rungs, seven pixels apart (OMORI's), a little under the rails' tops.
        for (int k = 0; k < 12; k++) {
            float xc = -2.406F + 0.4375F * k;
            out.add(box(xc - 0.04F, t - r + 0.02F, b + r, xc + 0.04F, t - 0.02F, f - r, rungTop, rungSide, rungSide, ALL, true));
        }
        // Its four posts, at its corners, up to under the rails.
        for (float px : new float[]{-x, x - r}) {
            for (float pz : new float[]{f - r, b}) {
                out.add(box(px, 0, pz, px + r, t - r, pz + r, post, post, post, ALL, true));
            }
        }
    }

    // ---------------------------------------------------------------- the swing set

    /** Its middle across (its picture isn't quite in its middle), its bar's half length, top, thickness; its seats' tops. */
    public static final float SWING_MIDDLE = -0.125F, SWING_HALF = 2.69F, SWING_TOP = 2.94F, SWING_BAR = 0.125F, SEAT_TOP = 0.6F;
    /** Where its ropes hang from its middle (blocks across); where they end over the seats; its seats' middles. */
    private static final float[] ROPES = {-1.655F, -0.405F, 0.405F, 1.655F};
    private static final float ROPE_END = 0.81F, SEAT_HALF = 0.53F, SEAT_DEPTH = 0.15F, SEAT_THICK = 0.12F;
    /** Its legs' feet: the outer (front) one this far out past the bar's end and forward, the inner (back) one in and back. */
    private static final float OUTER_TOP = -0.09F, OUTER_FOOT = 0.07F, INNER_TOP = -0.285F, INNER_FOOT = -0.475F, LEG_FORWARD = 0.2F,
            LEG_BACK = -0.2F, LEG = 0.0625F, BRACE_Y = 1.25F;

    /** Its seats' middles (blocks across from the thing's middle). */
    public static float[] swingSeats() {
        return new float[]{SWING_MIDDLE + (ROPES[0] + ROPES[1]) / 2, SWING_MIDDLE + (ROPES[2] + ROPES[3]) / 2};
    }

    private static void swing(List<Part> out, int variant) {
        // (The FOREST PLAYGROUND's picture, or BLACK SPACE's own drawing of it.)
        boolean forest = variant == 0;
        Paint barTop = forest ? new Paint(21, 45) : new Paint(8, 2), barSide = forest ? new Paint(23, 46) : new Paint(8, 3);
        Paint ringTop = forest ? new Paint(35, 45) : new Paint(19, 1), ringSide = forest ? new Paint(35, 46) : new Paint(19, 2);
        Paint rope = forest ? new Paint(35, 50) : new Paint(19, 10);
        Paint seatTop = forest ? new Paint(37, 82) : new Paint(25, 39), seatSide = forest ? new Paint(37, 85) : new Paint(25, 42),
                seatUnder = forest ? new Paint(38, 86) : new Paint(25, 43);
        Paint lit = forest ? new Paint(19, 51) : new Paint(2, 20), shade = forest ? new Paint(24, 51) : new Paint(9, 20),
                brace = forest ? new Paint(22, 72) : new Paint(7, 29);
        float m = SWING_MIDDLE, h = SWING_HALF, top = SWING_TOP, bar = SWING_BAR, under = top - bar;
        out.add(box(m - h, under, -bar / 2, m + h, top, bar / 2, barTop, barSide, barSide, ALL, true));
        for (int s = -1; s <= 1; s += 2) {
            // Each end's legs: the outer one forward a little, lit; the inner one back, in shade; braced together.
            V outerTop = new V(m + s * (h + OUTER_TOP), under, 0), outerFoot = new V(m + s * (h + OUTER_FOOT), 0, LEG_FORWARD);
            V innerTop = new V(m + s * (h + INNER_TOP), under, 0), innerFoot = new V(m + s * (h + INNER_FOOT), 0, LEG_BACK);
            out.add(rod(outerFoot, outerTop, LEG, lit, lit, lit, ALL, true));
            out.add(rod(innerFoot, innerTop, LEG, shade, shade, shade, ALL, true));
            float k = BRACE_Y / under;
            out.add(rod(innerFoot.lerp(innerTop, k), outerFoot.lerp(outerTop, k), 0.045F, brace, brace, brace, ALL, true));
        }
        for (float rx : ROPES) {
            float x = m + rx;
            // Its ring on the bar, its rope (OMORI's ropes have no outline), the rope's V down to its seat's end.
            out.add(box(x - 0.094F, under - 0.025F, -bar / 2 - 0.025F, x + 0.094F, top + 0.025F, bar / 2 + 0.025F, ringTop, ringSide, ringSide, ALL, true));
            out.add(box(x - 0.022F, ROPE_END, -0.022F, x + 0.022F, under, 0.022F, rope, rope, rope, NONE, false));
            float end = x + (Math.abs(rx) > 1 ? Math.signum(rx) * -0.09F : Math.signum(rx) * 0.09F);
            for (float z : new float[]{-SEAT_DEPTH + 0.03F, SEAT_DEPTH - 0.03F}) {
                out.add(rod(new V(x, ROPE_END, 0), new V(end, SEAT_TOP, z), 0.018F, rope, rope, rope, NONE, false));
            }
        }
        for (float sx : swingSeats()) {
            out.add(box(sx - SEAT_HALF, SEAT_TOP - SEAT_THICK, -SEAT_DEPTH, sx + SEAT_HALF, SEAT_TOP, SEAT_DEPTH, seatTop, seatSide, seatUnder, ALL, true));
        }
    }

    // ---------------------------------------------------------------- the slide

    /** Its chute's middle (z), its bed's width, its walls' thickness and height over the bed, the bed's thickness. */
    public static final float CHUTE_Z = -0.6F, BED_WIDE = 0.8F, WALL = 0.08F, WALL_HIGH = 0.22F, BED = 0.1F;
    /** Its chute from its end on the ground (west) to its platform's back (east), x; how high its bed is at its end. */
    public static final float CHUTE_END = -2.0F, PLATFORM_BACK = 1.85F, END_HIGH = 0.3F;
    /** Its ladder (face on, behind the platform: its rails' middles across, its z), its rungs apart, handles over the platform. */
    public static final float LADDER_LEFT = 1.06F, LADDER_RIGHT = 1.75F, LADDER_Z = -1.13F, RUNGS = 0.375F, HANDLES = 0.5F;

    /**
     * The bed's slope at x (up east): a short run out along the ground, a tight bend, then straight up at about 51 degrees
     * (OMORI's is steeper still), bending level into its platform (as tall as OMORI's: twice someone's height).
     */
    private static float slope(float x) {
        if (x < -1.7F) return 0.05F;
        if (x < -1.35F) return 0.05F + (x + 1.7F) / 0.35F * 1.2F;
        if (x < 0.95F) return 1.25F;
        if (x < 1.2F) return 1.25F * (1.2F - x) / 0.25F;
        return 0;
    }

    /** How high its bed's top is at x (blocks over the ground). */
    public static float bed(float x) {
        float y = END_HIGH, step = 0.01F;
        for (float at = CHUTE_END; at < Math.min(x, PLATFORM_BACK) - 1e-4F; at += step) {
            float s = Math.min(step, x - at);
            y += slope(at + s / 2) * s;
        }
        return y;
    }

    /** Its platform's height (the bed's at its top). */
    public static float platform() {
        return bed(PLATFORM_BACK);
    }

    /** Where its chute is cut into pieces (x, from its end up to its platform's back). */
    private static final float[] CUTS = {CHUTE_END, -1.7F, -1.6F, -1.5F, -1.42F, -1.35F, 0.95F, 1.03F, 1.11F, 1.2F, PLATFORM_BACK};

    private static void slide(List<Part> out, HsMap.Thing t) {
        Paint bedTop = at(t, 49, 24), pink = at(t, 44, 24), wallTop = at(t, 42, 24), groove = at(t, 46, 24);
        Paint railSide = at(t, 59, 40), railTop = at(t, 60, 30), rung = at(t, 52, 52), rungUnder = at(t, 49, 52);
        float z0 = CHUTE_Z - BED_WIDE / 2, z1 = CHUTE_Z + BED_WIDE / 2;
        for (int i = 0; i + 1 < CUTS.length; i++) {
            float xa = CUTS[i], xb = CUTS[i + 1], ya = bed(xa), yb = bed(xb);
            V along = new V(xb - xa, yb - ya, 0);
            boolean first = i == 0, last = i + 2 == CUTS.length;
            // Outlined along it (not across, where its pieces meet), but at its two ends.
            int edges = ALONG_A | (first ? 0x050 | 0x500 : 0) | (last ? 0x0A0 | 0xA00 : 0);
            out.add(new Part(new V(xa, ya - BED, z0), along, new V(0, BED, 0), new V(0, 0, BED_WIDE), bedTop, pink, pink, edges, true, true));
            // Its walls, both sides (light along their tops).
            for (float wz : new float[]{z0 - WALL, z1}) {
                out.add(new Part(new V(xa, ya - BED, wz), along, new V(0, BED + WALL_HIGH, 0), new V(0, 0, WALL), wallTop, pink, pink, edges, true, true));
            }
            // Its two grooves along the bed (OMORI's darker lines: one by its north wall, one most of the way across).
            for (float gz : new float[]{z0 + 0.03F, z0 + 0.56F}) {
                out.add(new Part(new V(xa, ya + 0.004F, gz), along, new V(0, 0.002F, 0), new V(0, 0, 0.05F), groove, groove, groove, NONE, false));
            }
        }
        float high = platform();
        // The platform's back: a wall at its east end, up to the handles' height.
        out.add(box(PLATFORM_BACK, high - BED, z0 - WALL, PLATFORM_BACK + WALL, high + WALL_HIGH, z1 + WALL, wallTop, pink, pink, ALL, true));
        // Its ladder behind the platform, face on: two rails from the ground up past it, rungs between.
        float rail = 0.1F;
        for (float rx : new float[]{LADDER_LEFT, LADDER_RIGHT}) {
            out.add(box(rx - rail / 2, 0, LADDER_Z - rail / 2, rx + rail / 2, high + HANDLES, LADDER_Z + rail / 2, railTop, railSide, railSide, ALL, true));
        }
        for (float y = RUNGS; y < high - 0.3F; y += RUNGS) {
            out.add(box(LADDER_LEFT + rail / 2, y - 0.04F, LADDER_Z - 0.035F, LADDER_RIGHT - rail / 2, y + 0.04F, LADDER_Z + 0.035F, rung, rung, rungUnder, ALL, true));
        }
        // A post under the platform's front corner (where OMORI's ladder's right rail stands, seen from the front).
        out.add(box(LADDER_RIGHT - rail / 2, 0, z1 - rail, LADDER_RIGHT + rail / 2, high - BED, z1, railTop, railSide, railSide, ALL, true));
    }

    // ---------------------------------------------------------------- the slide gone up and down (SlideRide)

    /** Where the rider stands at the ladder's foot (behind it, facing it), and on the platform, the bed's end, off it. */
    public static final V LADDER_FOOT = new V((LADDER_LEFT + LADDER_RIGHT) / 2, 0, LADDER_Z - 0.42F),
            ON_TOP = new V(1.5F, 0, CHUTE_Z), OFF = new V(CHUTE_END - 0.55F, 0, CHUTE_Z);

    /** All boxes players walk into (blocks from the thing's middle at its feet). */
    public static List<float[]> boxes(HsMap.Thing t) {
        List<float[]> out = new ArrayList<>();
        for (Part p : parts(t)) {
            if (p.solid()) p.boxes(out);
        }
        return out;
    }
}
